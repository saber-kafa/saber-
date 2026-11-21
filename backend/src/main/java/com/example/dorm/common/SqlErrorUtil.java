package com.example.dorm.common;

import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;

/**
 * 把数据库层的异常翻译成友好的中文提示。
 * <p>
 * 重点：MySQL 触发器通过 <code>SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='...'</code> 抛出的业务异常，
 * JDBC 会以 errorCode=1644、SQLState=45000 的 SQLException 抛出（消息内容即为中文提示），
 * 这里沿着 cause 链找到它并原样返回，保证前端看到的是「寝室床位已满」这类可读文案，
 * 而不是 "### Error updating database. Cause: java.sql.SQLException: ..."。
 * </p>
 */
public final class SqlErrorUtil {

    private SqlErrorUtil() {
    }

    /**
     * @return 友好的中文提示；无法识别时返回 null
     */
    public static String friendlyMessage(Throwable ex) {
        Throwable t = ex;
        int guard = 0;
        while (t != null && guard++ < 12) {
            if (t instanceof SQLException se) {
                String state = se.getSQLState();
                int code = se.getErrorCode();
                // 触发器 SIGNAL 抛出的自定义业务错误
                if ("45000".equals(state) || code == 1644) {
                    String msg = se.getMessage();
                    return msg == null ? "操作失败：数据库业务规则校验未通过" : msg;
                }
                switch (code) {
                    case 1062 -> {
                        return "保存失败：数据重复，编号/学号/账号已存在";
                    }
                    case 1451 -> {
                        return "删除失败：该数据已被其他数据引用，请先处理关联数据";
                    }
                    case 1452 -> {
                        return "保存失败：关联的上级数据不存在（请先维护公寓楼/寝室/学生）";
                    }
                    case 1406 -> {
                        return "保存失败：输入内容过长，超出字段允许长度";
                    }
                    case 1265, 1366 -> {
                        return "保存失败：字段值不合法（如性别、状态只能取系统预设值）";
                    }
                    case 3819 -> {
                        return "保存失败：数据不满足数据库检查约束（已住人数不能超过可住人数）";
                    }
                    case 1048 -> {
                        return "保存失败：必填字段不能为空";
                    }
                    default -> {
                        // 继续沿 cause 链查找
                    }
                }
            }
            if (t instanceof DuplicateKeyException) {
                return "保存失败：数据重复，编号/学号/账号已存在";
            }
            t = t.getCause();
        }
        return null;
    }
}
