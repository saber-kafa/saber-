package com.example.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.common.PageResult;
import com.example.dorm.dto.LogQuery;
import com.example.dorm.entity.OperationLog;
import com.example.dorm.mapper.OperationLogMapper;
import com.example.dorm.security.LoginUser;
import com.example.dorm.security.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 操作日志服务
 */
@Slf4j
@Service
public class OperationLogService {

    private final OperationLogMapper operationLogMapper;

    public OperationLogService(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    /** 记录当前登录用户的操作 */
    public void record(String action, String targetType, Long targetId, String detail) {
        recordAs(UserContext.get(), action, targetType, targetId, detail);
    }

    /** 指定操作人记录（登录接口使用，此时还没有登录态） */
    public void recordAs(LoginUser user, String action, String targetType, Long targetId, String detail) {
        try {
            OperationLog entity = new OperationLog();
            entity.setAction(action);
            entity.setTargetType(targetType);
            entity.setTargetId(targetId);
            entity.setDetail(detail != null && detail.length() > 500 ? detail.substring(0, 500) : detail);
            if (user != null) {
                entity.setUserId(user.getId());
                entity.setUsername(user.getUsername());
            }
            operationLogMapper.insert(entity);
        } catch (Exception e) {
            // 日志失败不影响主业务
            log.warn("写操作日志失败: {}", e.getMessage());
        }
    }

    public PageResult<OperationLog> page(LogQuery q) {
        LambdaQueryWrapper<OperationLog> w = new LambdaQueryWrapper<>();
        if (hasText(q.getUsername())) {
            w.like(OperationLog::getUsername, q.getUsername());
        }
        if (hasText(q.getAction())) {
            w.like(OperationLog::getAction, q.getAction());
        }
        if (hasText(q.getTargetType())) {
            w.eq(OperationLog::getTargetType, q.getTargetType());
        }
        if (hasText(q.getStartDate())) {
            w.ge(OperationLog::getCreatedAt, LocalDate.parse(q.getStartDate()).atStartOfDay());
        }
        if (hasText(q.getEndDate())) {
            w.le(OperationLog::getCreatedAt, LocalDate.parse(q.getEndDate()).atTime(23, 59, 59));
        }
        if (hasText(q.getKeyword())) {
            String kw = q.getKeyword();
            w.and(x -> x.like(OperationLog::getDetail, kw).or().like(OperationLog::getUsername, kw));
        }
        w.orderByDesc(OperationLog::getId);
        Page<OperationLog> page = new Page<>(q.getPage(), q.getSize());
        return PageResult.of(operationLogMapper.selectPage(page, w));
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
