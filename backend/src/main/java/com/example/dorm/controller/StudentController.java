package com.example.dorm.controller;

import com.example.dorm.common.PageResult;
import com.example.dorm.common.Result;
import com.example.dorm.dto.StudentQuery;
import com.example.dorm.dto.StudentSaveRequest;
import com.example.dorm.security.RequireRole;
import com.example.dorm.service.StudentService;
import com.example.dorm.vo.StudentVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生基本信息管理
 * <p>查询接口管理员与教师均可访问；增删改仅管理员。</p>
 */
@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    /** 分页查询：支持学号、姓名、专业、班级、公寓、寝室、状态筛选 */
    @GetMapping
    public Result<PageResult<StudentVO>> page(@Valid StudentQuery query) {
        return Result.ok(studentService.page(query));
    }

    @GetMapping("/{id}")
    public Result<StudentVO> detail(@PathVariable Long id) {
        return Result.ok(studentService.detail(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public Result<Long> create(@Valid @RequestBody StudentSaveRequest request) {
        return Result.ok("新增成功", studentService.create(request));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody StudentSaveRequest request) {
        studentService.update(id, request);
        return Result.ok("修改成功", null);
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return Result.ok("删除成功", null);
    }
}
