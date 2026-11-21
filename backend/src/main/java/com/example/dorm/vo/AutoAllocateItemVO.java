package com.example.dorm.vo;

import lombok.Data;

/**
 * 自动分配 - 单个学生结果
 */
@Data
public class AutoAllocateItemVO {

    private Long studentId;
    private String studentNo;
    private String studentName;
    private String className;
    private String gender;

    private boolean success;

    private Long apartmentId;
    private String apartmentNo;
    private Long roomId;
    private String roomNo;
    private Integer bedNo;

    /** 失败原因（成功时为空） */
    private String reason;
}
