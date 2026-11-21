package com.example.dorm.controller;

import com.example.dorm.common.PageResult;
import com.example.dorm.common.Result;
import com.example.dorm.dto.AdjustRequest;
import com.example.dorm.dto.AllocationQuery;
import com.example.dorm.dto.AutoAllocateRequest;
import com.example.dorm.dto.CheckoutRequest;
import com.example.dorm.dto.ManualAllocateRequest;
import com.example.dorm.service.AllocationService;
import com.example.dorm.vo.AllocationVO;
import com.example.dorm.vo.AutoAllocateResultVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 寝室分配管理：手工分配、自动分配、调宿、退宿、分配记录查询
 * <p>管理员与负责教师均可访问（教师的班级范围在服务层校验）。</p>
 */
@RestController
@RequestMapping("/api/allocations")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    /** 手工分配 */
    @PostMapping("/manual")
    public Result<AllocationVO> manual(@Valid @RequestBody ManualAllocateRequest request) {
        return Result.ok("分配成功", allocationService.manual(request));
    }

    /** 自动分配（返回每个学生的成功/失败原因） */
    @PostMapping("/auto")
    public Result<AutoAllocateResultVO> auto(@RequestBody AutoAllocateRequest request) {
        AutoAllocateResultVO result = allocationService.autoAllocate(request);
        String message = String.format("自动分配完成：成功 %d 人，失败 %d 人",
                result.getSuccessCount(), result.getFailCount());
        return Result.ok(message, result);
    }

    /** 调宿 */
    @PostMapping("/adjust")
    public Result<AllocationVO> adjust(@Valid @RequestBody AdjustRequest request) {
        return Result.ok("调宿成功", allocationService.adjust(request));
    }

    /** 退宿：释放床位并记录 */
    @PostMapping("/checkout")
    public Result<Void> checkout(@Valid @RequestBody CheckoutRequest request) {
        allocationService.checkout(request);
        return Result.ok("退宿成功，床位已释放", null);
    }

    /** 分页查询分配记录 */
    @GetMapping
    public Result<PageResult<AllocationVO>> page(@Valid AllocationQuery query) {
        return Result.ok(allocationService.page(query));
    }

    /** 查询某学生的分配历史 */
    @GetMapping("/student/{studentId}")
    public Result<List<AllocationVO>> history(@PathVariable Long studentId) {
        return Result.ok(allocationService.historyByStudent(studentId));
    }
}
