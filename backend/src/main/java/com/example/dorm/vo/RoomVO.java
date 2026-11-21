package com.example.dorm.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 寝室列表 / 详情（带公寓信息、空床、可用床位号）
 */
@Data
public class RoomVO {

    private Long id;
    private String roomNo;
    private Long apartmentId;
    private String apartmentNo;
    private String apartmentName;
    private String genderType;
    private Integer floorNo;
    private Integer capacity;
    private Integer occupiedCount;
    /** 空床数 = capacity - occupiedCount */
    private Integer freeCount;
    /** 可用床位号，如 [4] */
    private List<Integer> freeBeds = new ArrayList<>();
    private BigDecimal fee;
    private String phone;
    private String status;
    private LocalDateTime createdAt;
}
