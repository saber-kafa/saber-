package com.example.dorm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 公寓楼房基本信息
 */
@Data
@TableName("apartment")
public class Apartment {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 公寓楼号（唯一） */
    private String apartmentNo;

    /** 公寓名称 */
    private String name;

    /** 楼层数 */
    private Integer floors;

    /** 房间数 */
    private Integer roomsCount;

    /** 性别类型：男 / 女 / 混合 */
    private String genderType;

    /** 启用时间 */
    private LocalDate openDate;

    private String address;

    /** 正常 / 停用 */
    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
