package com.example.dorm.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学生新增 / 修改请求
 */
@Data
public class StudentSaveRequest {

    @NotBlank(message = "学号不能为空")
    @Size(max = 30, message = "学号长度不能超过 30")
    private String studentNo;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名长度不能超过 50")
    private String name;

    @NotBlank(message = "性别不能为空")
    @Pattern(regexp = "男|女", message = "性别只能是「男」或「女」")
    private String gender;

    @Size(max = 30, message = "民族长度不能超过 30")
    private String ethnicity;

    @Size(max = 50, message = "专业长度不能超过 50")
    private String major;

    @Size(max = 50, message = "班级长度不能超过 50")
    private String className;

    @Size(max = 20, message = "联系方式长度不能超过 20")
    private String phone;

    private Long apartmentId;

    private Long roomId;

    @Min(value = 1, message = "床位号最小为 1")
    @Max(value = 20, message = "床位号最大为 20")
    private Integer bedNo;

    /** 可选：未分配 / 已入住 / 退宿 */
    @Pattern(regexp = "未分配|已入住|退宿", message = "状态只能是 未分配/已入住/退宿")
    private String status;
}
