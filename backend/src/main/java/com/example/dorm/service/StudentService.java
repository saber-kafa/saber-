package com.example.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.common.BizException;
import com.example.dorm.common.PageResult;
import com.example.dorm.dto.StudentQuery;
import com.example.dorm.dto.StudentSaveRequest;
import com.example.dorm.entity.Student;
import com.example.dorm.mapper.StudentMapper;
import com.example.dorm.security.LoginUser;
import com.example.dorm.security.UserContext;
import com.example.dorm.vo.StudentVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 学生管理服务
 * <p>新增学生时若指定了寝室，会走一遍完整的分配流程（写分配记录 + 触发器校验）。</p>
 */
@Service
public class StudentService {

    private final StudentMapper studentMapper;
    private final AllocationService allocationService;
    private final OperationLogService operationLogService;

    public StudentService(StudentMapper studentMapper, AllocationService allocationService,
                          OperationLogService operationLogService) {
        this.studentMapper = studentMapper;
        this.allocationService = allocationService;
        this.operationLogService = operationLogService;
    }

    public PageResult<StudentVO> page(StudentQuery q) {
        LoginUser current = UserContext.get();
        // 负责教师只能看到自己负责班级的学生
        if (current != null && !current.isAdmin() && !current.classList().isEmpty()) {
            q.setClassNames(current.classList());
        }
        Page<StudentVO> page = new Page<>(q.getPage(), q.getSize());
        return PageResult.of(studentMapper.selectStudentPage(page, q));
    }

    public StudentVO detail(Long id) {
        StudentVO vo = studentMapper.selectStudentDetail(id);
        if (vo == null) {
            throw new BizException("学生不存在（id=" + id + "）");
        }
        return vo;
    }

    public Student getEntity(Long id) {
        Student student = studentMapper.selectById(id);
        if (student == null) {
            throw new BizException("学生不存在（id=" + id + "）");
        }
        return student;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(StudentSaveRequest req) {
        String studentNo = req.getStudentNo().trim();
        Long exists = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, studentNo));
        if (exists != null && exists > 0) {
            throw new BizException("新增失败：学号 " + studentNo + " 已存在");
        }
        if (hasText(req.getPhone()) && !req.getPhone().matches("^[0-9+\\-]{6,20}$")) {
            throw new BizException("新增失败：联系方式格式不正确");
        }

        Student student = new Student();
        student.setStudentNo(studentNo);
        student.setName(req.getName().trim());
        student.setGender(req.getGender());
        student.setEthnicity(hasText(req.getEthnicity()) ? req.getEthnicity() : "汉族");
        student.setMajor(req.getMajor());
        student.setClassName(req.getClassName());
        student.setPhone(req.getPhone());
        student.setStatus("未分配");
        studentMapper.insert(student);

        operationLogService.record("新增学生", "STUDENT", student.getId(),
                String.format("新增学生 %s(%s)，%s，%s，%s",
                        student.getName(), student.getStudentNo(), student.getGender(),
                        student.getMajor(), student.getClassName()));

        // 新增时直接指定寝室：走分配流程，保证有分配记录且经过触发器校验
        if (req.getRoomId() != null) {
            allocationService.doManual(student.getId(), req.getRoomId(), req.getBedNo(),
                    "新增学生时直接分配寝室");
        }
        return student.getId();
    }

    /**
     * 只更新学生基本信息；寝室变更必须走 /api/allocations/* 接口，
     * 以保证分配记录与床位计数一致。
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, StudentSaveRequest req) {
        Student old = getEntity(id);
        String studentNo = req.getStudentNo().trim();
        Long dup = studentMapper.selectCount(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, studentNo)
                .ne(Student::getId, id));
        if (dup != null && dup > 0) {
            throw new BizException("修改失败：学号 " + studentNo + " 已被其他学生使用");
        }

        String status = old.getRoomId() != null
                ? "已入住"
                : ("退宿".equals(old.getStatus()) ? "退宿" : "未分配");

        LambdaUpdateWrapper<Student> uw = new LambdaUpdateWrapper<>();
        uw.eq(Student::getId, id)
                .set(Student::getStudentNo, studentNo)
                .set(Student::getName, req.getName().trim())
                .set(Student::getGender, req.getGender())
                .set(Student::getEthnicity, hasText(req.getEthnicity()) ? req.getEthnicity() : "汉族")
                .set(Student::getMajor, req.getMajor())
                .set(Student::getClassName, req.getClassName())
                .set(Student::getPhone, req.getPhone())
                .set(Student::getStatus, status);
        studentMapper.update(null, uw);

        operationLogService.record("修改学生", "STUDENT", id,
                String.format("修改学生 %s(%s) 的基本信息", req.getName(), studentNo));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Student old = getEntity(id);
        studentMapper.deleteById(id);
        operationLogService.record("删除学生", "STUDENT", id,
                String.format("删除学生 %s(%s)，触发器已自动释放床位", old.getName(), old.getStudentNo()));
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
