package com.example.dorm.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 寝室新增 / 修改请求
 */
@Data
public class RoomSaveRequest {

    @NotBlank(message = "寝室号不能为空")
    @Size(max = 20, message = "寝室号长度不能超过 20")
    private String roomNo;

    @NotNull(message = "请选择所属公寓楼")
    private Long apartmentId;

    @NotNull(message = "楼层不能为空")
    @Min(value = 1, message = "楼层至少为 1")
    private Integer floorNo;

    @NotNull(message = "可住人数不能为空")
    @Min(value = 1, message = "可住人数至少为 1")
    @Max(value = 20, message = "可住人数不能超过 20")
    private Integer capacity;

    @NotNull(message = "住宿费用不能为空")
    @DecimalMin(value = "0", message = "住宿费用不能为负数")
    private BigDecimal fee;

    @Size(max = 20, message = "电话长度不能超过 20")
    private String phone;

    @Pattern(regexp = "可用|维修|停用", message = "状态只能是 可用/维修/停用")
    private String status;
}
