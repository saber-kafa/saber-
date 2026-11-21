package com.example.dorm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统用户
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 摘要，永不返回给前端 */
    @JsonIgnore
    private String passwordHash;

    private String realName;

    /** ADMIN / TEACHER */
    private String role;

    /** 教师负责班级，英文逗号分隔 */
    private String manageClasses;

    /** 1 启用 0 禁用 */
    private Integer status;

    private LocalDateTime createdAt;
}
