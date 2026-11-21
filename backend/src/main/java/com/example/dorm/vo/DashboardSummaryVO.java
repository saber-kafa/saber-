package com.example.dorm.vo;

import lombok.Data;

/**
 * 看板汇总数据
 */
@Data
public class DashboardSummaryVO {

    private long apartmentCount;
    private long roomCount;
    private long totalBeds;
    private long occupiedBeds;
    private long freeBeds;
    /** 入住率（百分比，保留 2 位小数） */
    private double occupancyRate;
    /** 已入住学生数 */
    private long residentStudents;
    /** 未分配学生数 */
    private long unassignedStudents;
}
