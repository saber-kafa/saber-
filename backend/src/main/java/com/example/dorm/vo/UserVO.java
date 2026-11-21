package com.example.dorm.vo;

import lombok.Data;

import java.util.List;

/**
 * 当前用户信息（不含密码）
 */
@Data
public class UserVO {

    private Long id;

    private String username;

    private String realName;

    /** ADMIN / TEACHER */
    private String role;

    private String roleName;

    private String manageClasses;

    private List<String> classList;
}
