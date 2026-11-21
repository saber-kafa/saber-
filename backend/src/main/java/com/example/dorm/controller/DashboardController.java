package com.example.dorm.controller;

import com.example.dorm.common.Result;
import com.example.dorm.service.DashboardService;
import com.example.dorm.vo.ApartmentOccupancyVO;
import com.example.dorm.vo.DashboardSummaryVO;
import com.example.dorm.vo.NameValueVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 统计看板
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** 公寓数、寝室数、总床位、已住床位、空床位、入住率 */
    @GetMapping("/summary")
    public Result<DashboardSummaryVO> summary() {
        return Result.ok(dashboardService.summary());
    }

    /** 各公寓入住率（柱状图） */
    @GetMapping("/occupancy-by-apartment")
    public Result<List<ApartmentOccupancyVO>> occupancyByApartment() {
        return Result.ok(dashboardService.occupancyByApartment());
    }

    /** 男女入住分布（饼图） */
    @GetMapping("/gender-distribution")
    public Result<List<NameValueVO>> genderDistribution() {
        return Result.ok(dashboardService.genderDistribution());
    }

    /** 民族分布（附加） */
    @GetMapping("/ethnicity-distribution")
    public Result<List<NameValueVO>> ethnicityDistribution() {
        return Result.ok(dashboardService.ethnicityDistribution());
    }
}
