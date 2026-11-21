package com.example.dorm.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学生分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class StudentQuery extends PageQuery {

    /** 学号，模糊匹配 */
    private String studentNo;

    /** 姓名，模糊匹配 */
    private String name;

    private String gender;

    private String major;

    private String className;

    private Long apartmentId;

    private Long roomId;

    /** 未分配 / 已入住 / 退宿 */
    private String status;

    /** 关键字：学号或姓名 */
    private String keyword;

    /** 仅查询未分配寝室的学生（自动分配页面用） */
    private Boolean onlyUnassigned;

    /** 班级范围（负责教师登录时由后端注入，限定只能看到自己负责的班级） */
    private java.util.List<String> classNames;
}
