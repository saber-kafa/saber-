package com.example.dorm.security;

import com.example.dorm.common.BizException;

/**
 * 当前登录用户上下文（ThreadLocal）
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    /** 获取当前用户，未登录时抛 401 */
    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw BizException.unauthorized("未登录或登录已过期，请重新登录");
        }
        return user;
    }

    /** 当前用户显示名（用于分配记录/日志的 allocated_by） */
    public static String currentName() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            return "system";
        }
        return user.getRealName() == null ? user.getUsername() : user.getRealName();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
