package com.example.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.common.BizException;
import com.example.dorm.common.PageResult;
import com.example.dorm.dto.RoomQuery;
import com.example.dorm.dto.RoomSaveRequest;
import com.example.dorm.entity.Apartment;
import com.example.dorm.entity.Room;
import com.example.dorm.entity.Student;
import com.example.dorm.mapper.ApartmentMapper;
import com.example.dorm.mapper.RoomMapper;
import com.example.dorm.mapper.StudentMapper;
import com.example.dorm.vo.RoomVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 寝室管理服务
 * <p>可住人数校验、费用变更日志全部由数据库触发器完成，服务层只做权限与友好提示。</p>
 */
@Service
public class RoomService {

    private final RoomMapper roomMapper;
    private final ApartmentMapper apartmentMapper;
    private final StudentMapper studentMapper;
    private final OperationLogService operationLogService;

    public RoomService(RoomMapper roomMapper, ApartmentMapper apartmentMapper,
                       StudentMapper studentMapper, OperationLogService operationLogService) {
        this.roomMapper = roomMapper;
        this.apartmentMapper = apartmentMapper;
        this.studentMapper = studentMapper;
        this.operationLogService = operationLogService;
    }

    public PageResult<RoomVO> page(RoomQuery q) {
        Page<RoomVO> page = new Page<>(q.getPage(), q.getSize());
        PageResult<RoomVO> result = PageResult.of(roomMapper.selectRoomPage(page, q));
        fillFreeBeds(result.getRecords());
        return result;
    }

    public RoomVO detail(Long id) {
        RoomVO vo = roomMapper.selectRoomDetail(id);
        if (vo == null) {
            throw new BizException("寝室不存在（id=" + id + "）");
        }
        fillFreeBeds(List.of(vo));
        return vo;
    }

    /** 查询可用寝室（可选择公寓、按学生性别过滤） */
    public List<RoomVO> available(Long apartmentId, String gender) {
        List<RoomVO> list = roomMapper.selectAvailableRooms(apartmentId, gender);
        fillFreeBeds(list);
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(RoomSaveRequest req) {
        Apartment apartment = apartmentMapper.selectById(req.getApartmentId());
        if (apartment == null) {
            throw new BizException("新增失败：所属公寓楼不存在");
        }
        Long dup = roomMapper.selectCount(new LambdaQueryWrapper<Room>()
                .eq(Room::getApartmentId, req.getApartmentId())
                .eq(Room::getRoomNo, req.getRoomNo().trim()));
        if (dup != null && dup > 0) {
            throw new BizException("新增失败：公寓楼 " + apartment.getApartmentNo()
                    + " 下已存在寝室 " + req.getRoomNo());
        }
        if (req.getFloorNo() > apartment.getFloors()) {
            throw new BizException("新增失败：楼层 " + req.getFloorNo()
                    + " 超过该公寓楼的楼层数（" + apartment.getFloors() + " 层）");
        }

        Room entity = new Room();
        entity.setRoomNo(req.getRoomNo().trim());
        entity.setApartmentId(req.getApartmentId());
        entity.setFloorNo(req.getFloorNo());
        entity.setCapacity(req.getCapacity());
        entity.setOccupiedCount(0);
        entity.setFee(req.getFee());
        entity.setPhone(req.getPhone());
        entity.setStatus(hasText(req.getStatus()) ? req.getStatus() : "可用");
        roomMapper.insert(entity);
        apartmentMapper.updateRoomsCount(req.getApartmentId());

        operationLogService.record("新增寝室", "ROOM", entity.getId(),
                String.format("新增寝室 %s-%s（可住 %d 人，费用 %s 元）", apartment.getApartmentNo(),
                        entity.getRoomNo(), entity.getCapacity(), entity.getFee()));
        return entity.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, RoomSaveRequest req) {
        Room old = roomMapper.selectById(id);
        if (old == null) {
            throw new BizException("寝室不存在（id=" + id + "）");
        }
        Apartment apartment = apartmentMapper.selectById(req.getApartmentId());
        if (apartment == null) {
            throw new BizException("修改失败：所属公寓楼不存在");
        }
        if (!Objects.equals(old.getApartmentId(), req.getApartmentId())) {
            long occupied = old.getOccupiedCount() == null ? 0 : old.getOccupiedCount();
            if (occupied > 0) {
                throw new BizException("修改失败：该寝室已有 " + occupied
                        + " 名学生入住，不能更换所属公寓楼");
            }
        }
        Long dup = roomMapper.selectCount(new LambdaQueryWrapper<Room>()
                .eq(Room::getApartmentId, req.getApartmentId())
                .eq(Room::getRoomNo, req.getRoomNo().trim())
                .ne(Room::getId, id));
        if (dup != null && dup > 0) {
            throw new BizException("修改失败：该公寓楼下已存在寝室 " + req.getRoomNo());
        }

        // 触发器 trg_room_before_update 会拦截「可住人数 < 已住人数」
        LambdaUpdateWrapper<Room> uw = new LambdaUpdateWrapper<>();
        uw.eq(Room::getId, id)
                .set(Room::getRoomNo, req.getRoomNo().trim())
                .set(Room::getApartmentId, req.getApartmentId())
                .set(Room::getFloorNo, req.getFloorNo())
                .set(Room::getCapacity, req.getCapacity())
                .set(Room::getFee, req.getFee())
                .set(Room::getPhone, req.getPhone())
                .set(Room::getStatus, hasText(req.getStatus()) ? req.getStatus() : "可用");
        roomMapper.update(null, uw);

        if (!Objects.equals(old.getApartmentId(), req.getApartmentId())) {
            apartmentMapper.updateRoomsCount(old.getApartmentId());
        }
        apartmentMapper.updateRoomsCount(req.getApartmentId());

        operationLogService.record("修改寝室", "ROOM", id,
                String.format("修改寝室 %s-%s（可住 %d 人，费用 %s 元，原费用 %s 元）",
                        apartment.getApartmentNo(), req.getRoomNo(), req.getCapacity(),
                        req.getFee(), old.getFee()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Room old = roomMapper.selectById(id);
        if (old == null) {
            throw new BizException("寝室不存在（id=" + id + "）");
        }
        long occupied = old.getOccupiedCount() == null ? 0 : old.getOccupiedCount();
        Long studentCount = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getRoomId, id));
        if (occupied > 0 || (studentCount != null && studentCount > 0)) {
            throw new BizException("删除失败：该寝室还有 " + occupied + " 名学生入住，请先办理退宿");
        }
        roomMapper.deleteById(id);
        apartmentMapper.updateRoomsCount(old.getApartmentId());
        operationLogService.record("删除寝室", "ROOM", id,
                String.format("删除寝室 %s-%s", old.getApartmentId(), old.getRoomNo()));
    }

    /**
     * 计算每间寝室的空闲床位号（前端选择床位用）
     */
    private void fillFreeBeds(List<RoomVO> rooms) {
        if (rooms == null || rooms.isEmpty()) {
            return;
        }
        List<Long> roomIds = rooms.stream().map(RoomVO::getId).toList();
        List<Student> occupied = studentMapper.selectList(new LambdaQueryWrapper<Student>()
                .select(Student::getRoomId, Student::getBedNo)
                .in(Student::getRoomId, roomIds)
                .eq(Student::getStatus, "已入住")
                .isNotNull(Student::getBedNo));

        Map<Long, Set<Integer>> usedMap = new HashMap<>();
        for (Student s : occupied) {
            usedMap.computeIfAbsent(s.getRoomId(), k -> new HashSet<>()).add(s.getBedNo());
        }
        for (RoomVO room : rooms) {
            Set<Integer> used = usedMap.getOrDefault(room.getId(), Set.of());
            List<Integer> free = new ArrayList<>();
            int capacity = room.getCapacity() == null ? 0 : room.getCapacity();
            for (int i = 1; i <= capacity; i++) {
                if (!used.contains(i)) {
                    free.add(i);
                }
            }
            room.setFreeBeds(free);
            room.setFreeCount(free.size());
        }
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
