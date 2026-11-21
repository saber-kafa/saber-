package com.example.dorm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生基本信息
 */
@Data
@TableName("student")
public class Student {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学号（唯一） */
    private String studentNo;

    private String name;

    /** 男 / 女 */
    private String gender;

    /** 民族 */
    private String ethnicity;

    private String major;

    /** 班级 */
    private String className;

    private String phone;

    private Long apartmentId;

    /** 未分配寝室时为 null */
    private Long roomId;

    private Integer bedNo;

    /** 未分配 / 已入住 / 退宿 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
