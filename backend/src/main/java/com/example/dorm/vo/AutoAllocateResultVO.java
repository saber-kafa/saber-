package com.example.dorm.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 自动分配结果汇总（成功 + 每个学生失败原因）
 */
@Data
public class AutoAllocateResultVO {

    /** 参与分配的学生数 */
    private int total;

    private int successCount;

    private int failCount;

    private List<AutoAllocateItemVO> items = new ArrayList<>();

    public void addSuccess(AutoAllocateItemVO item) {
        item.setSuccess(true);
        items.add(item);
        successCount++;
        total++;
    }

    public void addFail(AutoAllocateItemVO item, String reason) {
        item.setSuccess(false);
        item.setReason(reason);
        items.add(item);
        failCount++;
        total++;
    }
}
