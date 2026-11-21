package com.example.dorm.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 操作日志分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LogQuery extends PageQuery {

    private String username;

    private String action;

    private String targetType;

    /** yyyy-MM-dd */
    private String startDate;

    private String endDate;

    private String keyword;
}
