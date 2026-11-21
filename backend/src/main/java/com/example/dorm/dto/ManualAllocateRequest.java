package com.example.dorm.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 手工分配请求
 */
@Data
public class ManualAllocateRequest {

    @NotNull(message = "请选择学生")
    private Long studentId;

    @NotNull(message = "请选择寝室")
    private Long roomId;

    /** 床位号，不传则由系统自动挑选最小空闲床位 */
    private Integer bedNo;

    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;
}
