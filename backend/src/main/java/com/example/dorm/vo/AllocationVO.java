package com.example.dorm.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 分配记录列表项
 */
@Data
public class AllocationVO {

    private Long id;
    private Long studentId;
    private String studentNo;
    private String studentName;
    private String className;
    private String gender;
    private Long apartmentId;
    private String apartmentNo;
    private Long roomId;
    private String roomNo;
    private Integer bedNo;
    private String allocationType;
    private String allocationTypeName;
    private String allocatedBy;
    private LocalDateTime allocatedAt;
    private String status;
    private String remark;
}
