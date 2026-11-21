package com.example.dorm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 公寓寝室基本信息
 * <p>occupied_count 由数据库触发器自动维护，业务代码不要直接改它</p>
 */
@Data
@TableName("room")
public class Room {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String roomNo;

    private Long apartmentId;

    /** 楼层 */
    private Integer floorNo;

    /** 可住人数 */
    private Integer capacity;

    /** 已住人数（触发器维护，只读） */
    private Integer occupiedCount;

    /** 住宿费用 */
    private BigDecimal fee;

    private String phone;

    /** 可用 / 维修 / 停用 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
