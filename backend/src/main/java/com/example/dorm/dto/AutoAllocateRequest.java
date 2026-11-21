package com.example.dorm.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 自动分配请求
 * <p>两种用法：① 指定 studentIds 精确分配；② 不传 studentIds，按 gender/major/className 条件筛选未分配学生。</p>
 */
@Data
public class AutoAllocateRequest {

    /** 指定学生 id 列表（优先） */
    private List<Long> studentIds;

    /** 筛选条件：性别 */
    private String gender;

    /** 筛选条件：专业 */
    private String major;

    /** 筛选条件：班级 */
    private String className;

    /** 限定公寓楼（为空表示在全部可用公寓中挑选） */
    private Long apartmentId;

    /**
     * 分配策略：
     * BALANCE      综合最优（默认，同专业/同班级/同民族 + 低楼层 + 低费用 + 少碎片）
     * CLASS_FIRST  同班同学优先
     * FLOOR_FIRST  低楼层优先
     */
    private String strategy = "BALANCE";

    /** 备注前缀 */
    private String remark;

    public String getStrategy() {
        if (strategy == null || strategy.isBlank()) {
            return "BALANCE";
        }
        return strategy;
    }
}
