package com.example.dorm.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 公寓楼分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ApartmentQuery extends PageQuery {

    private String apartmentNo;

    private String name;

    private String genderType;

    private String status;

    private String keyword;
}
