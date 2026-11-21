package com.example.dorm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 寝室住宿费用变更日志（由触发器 trg_room_after_update_fee 自动写入）
 */
@Data
@TableName("room_fee_log")
public class RoomFeeLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roomId;

    private BigDecimal oldFee;

    private BigDecimal newFee;

    private LocalDateTime changedAt;
}
