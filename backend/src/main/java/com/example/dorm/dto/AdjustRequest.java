package com.example.dorm.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 调宿请求
 */
@Data
public class AdjustRequest {

    @NotNull(message = "请选择学生")
    private Long studentId;

    @NotNull(message = "请选择新的寝室")
    private Long roomId;

    private Integer bedNo;

    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;
}
