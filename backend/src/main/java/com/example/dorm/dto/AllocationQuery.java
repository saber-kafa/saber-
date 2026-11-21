package com.example.dorm.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 分配记录分页查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AllocationQuery extends PageQuery {

    private Long studentId;

    private String studentNo;

    private String studentName;

    /** AUTO / MANUAL / ADJUST / CHECKOUT */
    private String allocationType;

    /** ACTIVE / ENDED */
    private String status;

    private Long apartmentId;

    private Long roomId;

    /** yyyy-MM-dd，含当天 */
    private String startDate;

    private String endDate;

    private String keyword;
}
