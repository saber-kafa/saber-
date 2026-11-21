package com.example.dorm.mapper;

import com.example.dorm.vo.ApartmentOccupancyVO;
import com.example.dorm.vo.DashboardSummaryVO;
import com.example.dorm.vo.NameValueVO;

import java.util.List;

/**
 * 统计看板 Mapper（纯聚合查询，无实体对应）
 */
public interface DashboardMapper {

    /** 总体汇总 */
    DashboardSummaryVO selectSummary();

    /** 各公寓入住率 */
    List<ApartmentOccupancyVO> selectOccupancyByApartment();

    /** 男女入住分布 */
    List<NameValueVO> selectGenderDistribution();

    /** 民族分布（附加统计） */
    List<NameValueVO> selectEthnicityDistribution();
}
