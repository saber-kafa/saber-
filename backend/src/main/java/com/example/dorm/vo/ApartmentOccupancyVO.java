package com.example.dorm.vo;

import lombok.Data;

/**
 * 各公寓入住率（ECharts 柱状图数据源）
 */
@Data
public class ApartmentOccupancyVO {

    private Long apartmentId;
    private String apartmentNo;
    private String apartmentName;
    private String genderType;
    private long roomCount;
    private long totalBeds;
    private long occupiedBeds;
    private long freeBeds;
    /** 入住率百分比 */
    private double occupancyRate;
}
