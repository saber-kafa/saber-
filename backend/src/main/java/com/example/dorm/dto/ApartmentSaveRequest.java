package com.example.dorm.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 公寓楼新增 / 修改请求
 */
@Data
public class ApartmentSaveRequest {

    @NotBlank(message = "公寓楼号不能为空")
    @Size(max = 20, message = "公寓楼号长度不能超过 20")
    private String apartmentNo;

    @NotBlank(message = "公寓名称不能为空")
    @Size(max = 50, message = "公寓名称长度不能超过 50")
    private String name;

    @NotNull(message = "楼层数不能为空")
    @Min(value = 1, message = "楼层数至少为 1")
    private Integer floors;

    @NotBlank(message = "性别类型不能为空")
    @Pattern(regexp = "男|女|混合", message = "性别类型只能是 男/女/混合")
    private String genderType;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate openDate;

    @Size(max = 200, message = "地址长度不能超过 200")
    private String address;

    @Pattern(regexp = "正常|停用", message = "状态只能是 正常/停用")
    private String status;
}
