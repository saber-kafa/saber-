package com.example.dorm.controller;

import com.example.dorm.common.PageResult;
import com.example.dorm.common.Result;
import com.example.dorm.dto.ApartmentQuery;
import com.example.dorm.dto.ApartmentSaveRequest;
import com.example.dorm.security.RequireRole;
import com.example.dorm.service.ApartmentService;
import com.example.dorm.vo.ApartmentVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 公寓楼房管理
 */
@RestController
@RequestMapping("/api/apartments")
public class ApartmentController {

    private final ApartmentService apartmentService;

    public ApartmentController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping
    public Result<PageResult<ApartmentVO>> page(@Valid ApartmentQuery query) {
        return Result.ok(apartmentService.page(query));
    }

    /** 下拉框数据源 */
    @GetMapping("/options")
    public Result<List<ApartmentVO>> options() {
        return Result.ok(apartmentService.listAll());
    }

    @GetMapping("/{id}")
    public Result<ApartmentVO> detail(@PathVariable Long id) {
        return Result.ok(apartmentService.detail(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public Result<Long> create(@Valid @RequestBody ApartmentSaveRequest request) {
        return Result.ok("新增成功", apartmentService.create(request));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ApartmentSaveRequest request) {
        apartmentService.update(id, request);
        return Result.ok("修改成功", null);
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        apartmentService.delete(id);
        return Result.ok("删除成功", null);
    }
}
