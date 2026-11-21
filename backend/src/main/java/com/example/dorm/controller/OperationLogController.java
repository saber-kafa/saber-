package com.example.dorm.controller;

import com.example.dorm.common.PageResult;
import com.example.dorm.common.Result;
import com.example.dorm.dto.LogQuery;
import com.example.dorm.entity.OperationLog;
import com.example.dorm.security.RequireRole;
import com.example.dorm.service.OperationLogService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志查询（仅管理员）
 */
@RestController
@RequestMapping("/api/logs")
@RequireRole("ADMIN")
public class OperationLogController {

    private final OperationLogService operationLogService;

    public OperationLogController(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @GetMapping
    public Result<PageResult<OperationLog>> page(@Valid LogQuery query) {
        return Result.ok(operationLogService.page(query));
    }
}
