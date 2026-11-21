package com.example.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.common.BizException;
import com.example.dorm.common.PageResult;
import com.example.dorm.common.SqlErrorUtil;
import com.example.dorm.dto.AdjustRequest;
import com.example.dorm.dto.AllocationQuery;
import com.example.dorm.dto.AutoAllocateRequest;
import com.example.dorm.dto.CheckoutRequest;
import com.example.dorm.dto.ManualAllocateRequest;
import com.example.dorm.entity.AllocationRecord;
import com.example.dorm.entity.Apartment;
import com.example.dorm.entity.Room;
import com.example.dorm.entity.Student;
import com.example.dorm.mapper.AllocationRecordMapper;
import com.example.dorm.mapper.ApartmentMapper;
import com.example.dorm.mapper.RoomMapper;
import com.example.dorm.mapper.StudentMapper;
import com.example.dorm.security.LoginUser;
import com.example.dorm.security.UserContext;
import com.example.dorm.vo.AllocationVO;
import com.example.dorm.vo.AutoAllocateItemVO;
import com.example.dorm.vo.AutoAllocateResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 寝室分配服务：手工分配 / 自动分配 / 调宿 / 退宿 / 分配记录
 * <p>
 * 重要约定：容量、性别、床位冲突等最终校验全部由数据库触发器完成，
 * 这里先做前置检查只为给出更友好的提示，真正的兜底在 MySQL 侧。
 * </p>
 */
@Slf4j
@Service
public class AllocationService {

    private final StudentMapper studentMapper;
    private final RoomMapper roomMapper;
    private final ApartmentMapper apartmentMapper;
    private final AllocationRecordMapper allocationRecordMapper;
    private final OperationLogService operationLogService;

    /** 每个学生单独一个事务，自动分配时一个失败不影响其它学生 */
    private final TransactionTemplate requiresNewTx;

    public AllocationService(StudentMapper studentMapper, RoomMapper roomMapper,
                             ApartmentMapper apartmentMapper,
                             AllocationRecordMapper allocationRecordMapper,
                             OperationLogService operationLogService,
                             PlatformTransactionManager transactionManager) {
        this.studentMapper = studentMapper;
        this.roomMapper = roomMapper;
        this.apartmentMapper = apartmentMapper;
        this.allocationRecordMapper = allocationRecordMapper;
        this.operationLogService = operationLogService;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // =========================================================================
    // 手工分配
    // =========================================================================
    @Transactional(rollbackFor = Exception.class)
    public AllocationVO manual(ManualAllocateRequest req) {
        return doManual(req.getStudentId(), req.getRoomId(), req.getBedNo(), req.getRemark());
    }

    @Transactional(rollbackFor = Exception.class)
    public AllocationVO doManual(Long studentId, Long roomId, Integer bedNo, String remark) {
        Student student = requireStudent(studentId);
        checkTeacherScope(student);
        if (student.getRoomId() != null) {
            throw new BizException("该学生已入住寝室（寝室 id=" + student.getRoomId()
                    + "），如需更换请使用「调宿」功能");
        }
        if (allocationRecordMapper.countActiveByStudent(studentId) > 0) {
            throw new BizException("该学生已存在有效的分配记录，请先办理退宿或调宿");
        }

        Room room = roomMapper.selectForUpdate(roomId);
        if (room == null) {
            throw new BizException("分配失败：指定的寝室不存在");
        }
        Integer finalBed = resolveBed(room, bedNo);

        AllocationRecord record = buildRecord(studentId, room, finalBed, "MANUAL", remark);
        // 触发器 trg_allocation_before_insert 会校验重复分配与容量
        allocationRecordMapper.insert(record);
        // 触发器 trg_student_before_update / after_update 会校验性别、床位并维护 occupied_count
        studentMapper.updateDorm(studentId, room.getApartmentId(), room.getId(), finalBed, "已入住");

        operationLogService.record("手工分配寝室", "STUDENT", studentId,
                String.format("学生 %s(%s) 分配至 %s-%s 寝室 %s 号床",
                        student.getName(), student.getStudentNo(),
                        apartmentNo(room.getApartmentId()), room.getRoomNo(), finalBed));
        return newestAllocation(studentId);
    }

    // =========================================================================
    // 调宿
    // =========================================================================
    @Transactional(rollbackFor = Exception.class)
    public AllocationVO adjust(AdjustRequest req) {
        return doAdjust(req.getStudentId(), req.getRoomId(), req.getBedNo(), req.getRemark());
    }

    @Transactional(rollbackFor = Exception.class)
    public AllocationVO doAdjust(Long studentId, Long roomId, Integer bedNo, String remark) {
        Student student = requireStudent(studentId);
        checkTeacherScope(student);
        if (student.getRoomId() == null) {
            throw new BizException("该学生当前未入住，请使用「手工分配」功能");
        }

        Room target = roomMapper.selectForUpdate(roomId);
        if (target == null) {
            throw new BizException("调宿失败：目标寝室不存在");
        }

        // 同寝室只换床位
        if (Objects.equals(student.getRoomId(), roomId)) {
            if (bedNo != null && !Objects.equals(bedNo, student.getBedNo())) {
                if (bedNo < 1 || bedNo > target.getCapacity()) {
                    throw new BizException("调宿失败：床位号超出该寝室的可住人数范围");
                }
                studentMapper.updateDorm(studentId, target.getApartmentId(), roomId, bedNo, "已入住");
                operationLogService.record("调整床位", "STUDENT", studentId,
                        String.format("学生 %s 在 %s-%s 寝室内调整床位 %s -> %s",
                                student.getName(), apartmentNo(target.getApartmentId()),
                                target.getRoomNo(), student.getBedNo(), bedNo));
            }
            return newestAllocation(studentId);
        }

        Integer finalBed = resolveBed(target, bedNo);
        // 先结束旧的有效记录，再写入新的 ACTIVE 记录（避免触发「重复有效分配」校验）
        allocationRecordMapper.endActiveByStudent(studentId);

        AllocationRecord record = buildRecord(studentId, target, finalBed, "ADJUST", remark);
        allocationRecordMapper.insert(record);
        // 触发器 4：旧寝室 -1，新寝室 +1
        studentMapper.updateDorm(studentId, target.getApartmentId(), target.getId(), finalBed, "已入住");

        operationLogService.record("调宿", "STUDENT", studentId,
                String.format("学生 %s(%s) 由寝室 %s 调整至 %s-%s 寝室 %s 号床",
                        student.getName(), student.getStudentNo(), student.getRoomId(),
                        apartmentNo(target.getApartmentId()), target.getRoomNo(), finalBed));
        return newestAllocation(studentId);
    }

    // =========================================================================
    // 退宿
    // =========================================================================
    @Transactional(rollbackFor = Exception.class)
    public void checkout(CheckoutRequest req) {
        doCheckout(req.getStudentId(), req.getRemark());
    }

    @Transactional(rollbackFor = Exception.class)
    public void doCheckout(Long studentId, String remark) {
        Student student = requireStudent(studentId);
        checkTeacherScope(student);
        if (student.getRoomId() == null) {
            throw new BizException("该学生当前未入住，无需退宿");
        }
        Long oldRoomId = student.getRoomId();
        String oldRoomText = apartmentNo(student.getApartmentId()) + "-" + roomNo(oldRoomId);

        // 1) 记录退宿历史（ENDED，保留原床位信息作为凭证）
        AllocationRecord record = new AllocationRecord();
        record.setStudentId(studentId);
        record.setApartmentId(student.getApartmentId());
        record.setRoomId(oldRoomId);
        record.setBedNo(student.getBedNo());
        record.setAllocationType("CHECKOUT");
        record.setAllocatedBy(UserContext.currentName());
        record.setAllocatedAt(LocalDateTime.now());
        record.setStatus("ENDED");
        record.setRemark(remark == null || remark.isBlank() ? "办理退宿，释放床位" : remark);
        allocationRecordMapper.insert(record);

        // 2) 结束原有效分配记录
        allocationRecordMapper.endActiveByStudent(studentId);

        // 3) 学生状态置为退宿：触发器 before_update 会清空 room_id，after_update 会让 occupied_count -1
        studentMapper.updateDorm(studentId, null, null, null, "退宿");

        operationLogService.record("退宿", "STUDENT", studentId,
                String.format("学生 %s(%s) 从 %s 寝室退宿，释放床位 %s",
                        student.getName(), student.getStudentNo(), oldRoomText, student.getBedNo()));
    }

    // =========================================================================
    // 自动分配
    // =========================================================================
    public AutoAllocateResultVO autoAllocate(AutoAllocateRequest req) {
        List<Student> students = resolveCandidates(req);
        AutoAllocateResultVO result = new AutoAllocateResultVO();
        if (students.isEmpty()) {
            return result;
        }

        final List<Apartment> apartments = apartmentMapper.selectList(null);
        final Map<Long, Apartment> apartmentMap = apartments.stream()
                .collect(Collectors.toMap(Apartment::getId, a -> a, (a, b) -> a));

        List<Room> usableRooms = roomMapper.selectAllUsableRooms();
        if (req.getApartmentId() != null) {
            usableRooms = usableRooms.stream()
                    .filter(r -> req.getApartmentId().equals(r.getApartmentId()))
                    .toList();
        }
        final List<Room> candidateRooms = usableRooms;

        // 现有入住情况（用于评分与床位挑选）
        Map<Long, List<Student>> occupants = loadOccupants();
        Map<Long, Integer> occupiedCount = new HashMap<>();
        occupants.forEach((roomId, list) -> occupiedCount.put(roomId, list.size()));

        LoginUser current = UserContext.require();
        int assigned = 0;

        for (Student student : students) {
            AutoAllocateItemVO item = toItem(student);

            if (student.getRoomId() != null) {
                result.addFail(item, "已入住寝室，无需重复分配");
                continue;
            }
            if (!canOperate(current, student)) {
                result.addFail(item, "无权分配该学生：只能操作您负责的班级");
                continue;
            }

            // ① 性别过滤：公寓 gender_type 必须是同性别或混合
            List<Room> genderRooms = candidateRooms.stream()
                    .filter(r -> genderMatched(apartmentMap.get(r.getApartmentId()), student.getGender()))
                    .toList();
            if (genderRooms.isEmpty()) {
                String reason = candidateRooms.isEmpty()
                        ? "无匹配空床：当前没有可用寝室"
                        : "性别不匹配：没有与该学生性别匹配的可用公寓";
                result.addFail(item, reason);
                continue;
            }

            // ② 容量过滤
            List<Room> roomsWithBed = genderRooms.stream()
                    .filter(r -> occupiedCount.getOrDefault(r.getId(), 0) < r.getCapacity())
                    .toList();
            if (roomsWithBed.isEmpty()) {
                result.addFail(item, "容量不足：符合性别条件的寝室均已住满");
                continue;
            }

            // ③ 打分挑选最优寝室
            Room best = roomsWithBed.stream()
                    .max(Comparator.comparingDouble(r -> score(r,
                            apartmentMap.get(r.getApartmentId()),
                            student,
                            occupants.getOrDefault(r.getId(), List.of()),
                            occupiedCount.getOrDefault(r.getId(), 0),
                            req.getStrategy())))
                    .orElse(null);
            if (best == null) {
                result.addFail(item, "无匹配空床");
                continue;
            }

            List<Student> roomOccupants = occupants.getOrDefault(best.getId(), List.of());
            Integer bedNo = pickFreeBed(best, roomOccupants);
            if (bedNo == null) {
                result.addFail(item, "容量不足：该寝室已无可用床位");
                continue;
            }

            String remark = buildRemark(req.getRemark(), student, roomOccupants);
            final AllocationRecord record = buildRecord(student.getId(), best, bedNo, "AUTO", remark);
            final Room target = best;

            try {
                requiresNewTx.executeWithoutResult(status -> {
                    allocationRecordMapper.insert(record);
                    studentMapper.updateDorm(student.getId(), target.getApartmentId(),
                            target.getId(), bedNo, "已入住");
                });
            } catch (Exception e) {
                String msg = SqlErrorUtil.friendlyMessage(e);
                if (msg == null || msg.isBlank()) {
                    msg = e.getMessage();
                }
                log.warn("自动分配失败 studentId={}, reason={}", student.getId(), msg);
                result.addFail(item, msg);
                continue;
            }

            // 同步内存状态，供后续学生打分使用
            occupiedCount.merge(target.getId(), 1, Integer::sum);
            List<Student> list = new ArrayList<>(occupants.getOrDefault(target.getId(), List.of()));
            Student copy = new Student();
            copy.setId(student.getId());
            copy.setName(student.getName());
            copy.setGender(student.getGender());
            copy.setMajor(student.getMajor());
            copy.setClassName(student.getClassName());
            copy.setEthnicity(student.getEthnicity());
            copy.setRoomId(target.getId());
            copy.setBedNo(bedNo);
            copy.setStatus("已入住");
            list.add(copy);
            occupants.put(target.getId(), list);

            Apartment targetApartment = apartmentMap.get(target.getApartmentId());
            item.setApartmentId(target.getApartmentId());
            item.setApartmentNo(targetApartment == null ? null : targetApartment.getApartmentNo());
            item.setRoomId(target.getId());
            item.setRoomNo(target.getRoomNo());
            item.setBedNo(bedNo);
            result.addSuccess(item);
            assigned++;
        }

        if (assigned > 0) {
            operationLogService.record("自动分配寝室", "SYSTEM", null,
                    String.format("自动分配完成：参与 %d 人，成功 %d 人，失败 %d 人，策略 %s",
                            result.getTotal(), result.getSuccessCount(), result.getFailCount(), req.getStrategy()));
        }
        return result;
    }

    /**
     * 自动分配打分：
     * 同班级 / 同专业 / 同民族 加分；已住人数越多（越紧凑）加分以减少碎片床位；
     * 楼层越高、费用越高 减分。
     */
    private double score(Room room, Apartment apartment, Student student, List<Student> roomOccupants,
                         int occupied, String strategy) {
        double wClass = 35;
        double wMajor = 40;
        double wEthnicity = 20;
        double wFloor = 3;
        double wFee = 0.01;
        // 独性别公寓（非混合）小幅加分：同等条件下优先把学生放进对应性别的宿舍楼
        double wSingleGender = 20;

        if ("CLASS_FIRST".equals(strategy)) {
            wClass = 80;
            wMajor = 30;
            wEthnicity = 10;
            wFloor = 1;
            wSingleGender = 10;
        } else if ("FLOOR_FIRST".equals(strategy)) {
            wClass = 15;
            wMajor = 20;
            wEthnicity = 5;
            wFloor = 15;
            wFee = 0.005;
            wSingleGender = 15;
        }

        int classHits = 0;
        int majorHits = 0;
        int ethnicityHits = 0;
        for (Student occupant : roomOccupants) {
            if (same(occupant.getClassName(), student.getClassName())) {
                classHits++;
            }
            if (same(occupant.getMajor(), student.getMajor())) {
                majorHits++;
            }
            if (same(occupant.getEthnicity(), student.getEthnicity())) {
                ethnicityHits++;
            }
        }

        // 每个维度只取一次主要加分，额外同伴有少量加成，
        // 避免「室友多」压过「同专业/同班级」的优先级。
        double score = hits(classHits, wClass) + hits(majorHits, wMajor) + hits(ethnicityHits, wEthnicity);
        if (apartment != null && !"混合".equals(apartment.getGenderType())) {
            score += wSingleGender;
        }
        // 减少碎片：已有入住越多越优先
        score += occupied * 2.0;
        // 低楼层优先
        score -= room.getFloorNo() == null ? 0 : room.getFloorNo() * wFloor;
        // 费用越低越好
        if (room.getFee() != null) {
            score -= room.getFee().doubleValue() * wFee;
        }
        return score;
    }

    /** 命中加分：首个同伴给全额权重，其后每个同伴再加 15% */
    private double hits(int count, double weight) {
        if (count <= 0) {
            return 0;
        }
        return weight + (count - 1) * weight * 0.15;
    }

    private String buildRemark(String base, Student student, List<Student> roomOccupants) {
        StringBuilder sb = new StringBuilder(base == null ? "" : base.trim());
        if (roomOccupants.isEmpty()) {
            return sb.toString();
        }
        boolean sameClass = roomOccupants.stream().anyMatch(o -> same(o.getClassName(), student.getClassName()));
        boolean sameMajor = roomOccupants.stream().anyMatch(o -> same(o.getMajor(), student.getMajor()));
        boolean sameEthnicity = roomOccupants.stream().anyMatch(o -> same(o.getEthnicity(), student.getEthnicity()));
        if (!sameClass) {
            append(sb, "跨班级混住");
        }
        if (!sameMajor) {
            append(sb, "跨专业混住");
        }
        if (!sameEthnicity) {
            append(sb, "跨民族混住");
        }
        return sb.toString();
    }

    private void append(StringBuilder sb, String text) {
        if (sb.length() > 0) {
            sb.append("；");
        }
        sb.append(text);
    }

    // =========================================================================
    // 查询
    // =========================================================================
    public PageResult<AllocationVO> page(AllocationQuery q) {
        Page<AllocationVO> page = new Page<>(q.getPage(), q.getSize());
        PageResult<AllocationVO> result = PageResult.of(allocationRecordMapper.selectAllocationPage(page, q));
        result.getRecords().forEach(this::decorate);
        return result;
    }

    public List<AllocationVO> historyByStudent(Long studentId) {
        requireStudent(studentId);
        List<AllocationVO> list = allocationRecordMapper.selectByStudentId(studentId);
        list.forEach(this::decorate);
        return list;
    }

    private void decorate(AllocationVO vo) {
        vo.setAllocationTypeName(switch (vo.getAllocationType() == null ? "" : vo.getAllocationType()) {
            case "AUTO" -> "自动分配";
            case "MANUAL" -> "手工分配";
            case "ADJUST" -> "调宿";
            case "CHECKOUT" -> "退宿";
            default -> vo.getAllocationType();
        });
    }

    // =========================================================================
    // 内部工具
    // =========================================================================
    private List<Student> resolveCandidates(AutoAllocateRequest req) {
        if (req.getStudentIds() != null && !req.getStudentIds().isEmpty()) {
            List<Student> list = studentMapper.selectBatchIds(req.getStudentIds());
            // 保持传入顺序
            Map<Long, Student> map = list.stream().collect(Collectors.toMap(Student::getId, s -> s, (a, b) -> a));
            return req.getStudentIds().stream().map(map::get).filter(Objects::nonNull).toList();
        }
        LambdaQueryWrapper<Student> w = new LambdaQueryWrapper<>();
        w.isNull(Student::getRoomId);
        if (hasText(req.getGender())) {
            w.eq(Student::getGender, req.getGender());
        }
        if (hasText(req.getMajor())) {
            w.like(Student::getMajor, req.getMajor());
        }
        if (hasText(req.getClassName())) {
            w.like(Student::getClassName, req.getClassName());
        }
        LoginUser current = UserContext.get();
        if (current != null && !current.isAdmin() && !current.classList().isEmpty()) {
            w.in(Student::getClassName, current.classList());
        }
        w.orderByAsc(Student::getId);
        return studentMapper.selectList(w);
    }

    private Map<Long, List<Student>> loadOccupants() {
        List<Student> residents = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                .eq(Student::getStatus, "已入住")
                .isNotNull(Student::getRoomId));
        return residents.stream().collect(Collectors.groupingBy(Student::getRoomId));
    }

    private boolean genderMatched(Apartment apartment, String gender) {
        if (apartment == null) {
            return false;
        }
        if (!"正常".equals(apartment.getStatus())) {
            return false;
        }
        return "混合".equals(apartment.getGenderType()) || Objects.equals(apartment.getGenderType(), gender);
    }

    private Integer pickFreeBed(Room room, List<Student> occupants) {
        Set<Integer> used = new HashSet<>();
        for (Student s : occupants) {
            if (s.getBedNo() != null) {
                used.add(s.getBedNo());
            }
        }
        for (int i = 1; i <= room.getCapacity(); i++) {
            if (!used.contains(i)) {
                return i;
            }
        }
        return null;
    }

    private Integer resolveBed(Room room, Integer bedNo) {
        Set<Integer> used = new HashSet<>();
        studentMapper.selectList(new LambdaQueryWrapper<Student>()
                        .select(Student::getBedNo)
                        .eq(Student::getRoomId, room.getId())
                        .eq(Student::getStatus, "已入住")
                        .isNotNull(Student::getBedNo))
                .forEach(s -> used.add(s.getBedNo()));

        if (bedNo != null) {
            if (bedNo < 1 || bedNo > room.getCapacity()) {
                throw new BizException("分配失败：床位号超出该寝室的可住人数范围（1-"
                        + room.getCapacity() + "）");
            }
            if (used.contains(bedNo)) {
                throw new BizException("分配失败：该床位已被其他学生占用，请选择其他床位");
            }
            return bedNo;
        }
        for (int i = 1; i <= room.getCapacity(); i++) {
            if (!used.contains(i)) {
                return i;
            }
        }
        throw new BizException("分配失败：该寝室已无可用床位");
    }

    private Student requireStudent(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new BizException("学生不存在（id=" + studentId + "）");
        }
        return student;
    }

    private void checkTeacherScope(Student student) {
        LoginUser current = UserContext.require();
        if (!canOperate(current, student)) {
            throw BizException.forbidden("无权操作该学生：负责教师只能管理自己负责的班级（"
                    + current.getManageClasses() + "）");
        }
    }

    private boolean canOperate(LoginUser current, Student student) {
        if (current == null || current.isAdmin()) {
            return true;
        }
        List<String> classes = current.classList();
        if (classes.isEmpty()) {
            return true;
        }
        return student.getClassName() != null && classes.contains(student.getClassName());
    }

    private AllocationRecord buildRecord(Long studentId, Room room, Integer bedNo,
                                         String type, String remark) {
        AllocationRecord record = new AllocationRecord();
        record.setStudentId(studentId);
        record.setApartmentId(room.getApartmentId());
        record.setRoomId(room.getId());
        record.setBedNo(bedNo);
        record.setAllocationType(type);
        record.setAllocatedBy(UserContext.currentName());
        record.setAllocatedAt(LocalDateTime.now());
        record.setStatus("ACTIVE");
        record.setRemark(remark);
        return record;
    }

    private AllocationVO newestAllocation(Long studentId) {
        List<AllocationVO> list = allocationRecordMapper.selectByStudentId(studentId);
        if (list.isEmpty()) {
            return null;
        }
        AllocationVO vo = list.get(0);
        decorate(vo);
        return vo;
    }

    private AutoAllocateItemVO toItem(Student student) {
        AutoAllocateItemVO item = new AutoAllocateItemVO();
        item.setStudentId(student.getId());
        item.setStudentNo(student.getStudentNo());
        item.setStudentName(student.getName());
        item.setClassName(student.getClassName());
        item.setGender(student.getGender());
        return item;
    }

    private String apartmentNo(Long apartmentId) {
        if (apartmentId == null) {
            return "-";
        }
        Apartment apartment = apartmentMapper.selectById(apartmentId);
        return apartment == null ? String.valueOf(apartmentId) : apartment.getApartmentNo();
    }

    private String roomNo(Long roomId) {
        if (roomId == null) {
            return "-";
        }
        Room room = roomMapper.selectById(roomId);
        return room == null ? String.valueOf(roomId) : room.getRoomNo();
    }

    private boolean same(String a, String b) {
        return a != null && a.equals(b);
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
