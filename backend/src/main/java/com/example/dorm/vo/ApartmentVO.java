package com.example.dorm.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 公寓楼列表（带床位数统计）
 */
@Data
public class ApartmentVO {

    private Long id;
    private String apartmentNo;
    private String name;
    private Integer floors;
    private Integer roomsCount;
    private String genderType;
    private LocalDate openDate;
    private String address;
    private String status;
    private Integer roomCount;
    private Integer totalBeds;
    private Integer occupiedBeds;
    private LocalDateTime createdAt;
}
