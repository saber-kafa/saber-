package com.example.dorm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.dto.AllocationQuery;
import com.example.dorm.entity.AllocationRecord;
import com.example.dorm.vo.AllocationVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 寝室分配记录 Mapper
 */
public interface AllocationRecordMapper extends BaseMapper<AllocationRecord> {

    IPage<AllocationVO> selectAllocationPage(Page<AllocationVO> page, @Param("q") AllocationQuery query);

    List<AllocationVO> selectByStudentId(@Param("studentId") Long studentId);

    /** 把该学生所有 ACTIVE 记录置为 ENDED */
    int endActiveByStudent(@Param("studentId") Long studentId);

    /** 该学生是否已有 ACTIVE 记录 */
    int countActiveByStudent(@Param("studentId") Long studentId);
}
