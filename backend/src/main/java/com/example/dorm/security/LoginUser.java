package com.example.dorm.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录态（从 JWT 中解析得到）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {

    private Long id;
    private String username;
    private String realName;
    /** ADMIN / TEACHER */
    private String role;
    /** 教师负责班级，英文逗号分隔，为空表示不限 */
    private String manageClasses;

    /** 当前用户是否为管理员 */
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    /** 教师可见的班级集合，空集合表示不限 */
    public java.util.List<String> classList() {
        if (manageClasses == null || manageClasses.isBlank()) {
            return java.util.List.of();
        }
        return java.util.Arrays.stream(manageClasses.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
