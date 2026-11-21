package com.example.dorm.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 寝室分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RoomQuery extends PageQuery {

    private Long apartmentId;

    private Integer floorNo;

    /** 可用 / 维修 / 停用 */
    private String status;

    /** 只看还有空床的寝室 */
    private Boolean hasFreeBed;

    private String roomNo;

    /** 按性别过滤（只返回该性别可住的寝室） */
    private String gender;
}
