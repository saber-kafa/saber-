package com.example.dorm.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 退宿请求
 */
@Data
public class CheckoutRequest {

    @NotNull(message = "请选择学生")
    private Long studentId;

    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;
}
