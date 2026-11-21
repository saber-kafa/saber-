package com.example.dorm.vo;

import lombok.Data;

/**
 * 登录返回：JWT + 当前用户信息
 */
@Data
public class LoginVO {

    private String token;

    private String tokenType = "Bearer";

    /** 有效期（秒） */
    private long expiresIn;

    private UserVO user;
}
