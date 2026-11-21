package com.example.dorm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 寝室分配记录（自动分配 / 手工分配 / 调宿 / 退宿历史）
 */
@Data
@TableName("allocation_record")
public class AllocationRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long apartmentId;

    private Long roomId;

    private Integer bedNo;

    /** AUTO / MANUAL / ADJUST / CHECKOUT */
    private String allocationType;

    /** 操作人 */
    private String allocatedBy;

    private LocalDateTime allocatedAt;

    /** ACTIVE / ENDED */
    private String status;

    private String remark;
}
