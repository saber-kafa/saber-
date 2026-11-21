package com.example.dorm.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生列表 / 详情（带公寓、寝室的可读名称）
 */
@Data
public class StudentVO {

    private Long id;
    private String studentNo;
    private String name;
    private String gender;
    private String ethnicity;
    private String major;
    private String className;
    private String phone;
    private Long apartmentId;
    private String apartmentNo;
    private String apartmentName;
    private Long roomId;
    private String roomNo;
    private Integer bedNo;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
