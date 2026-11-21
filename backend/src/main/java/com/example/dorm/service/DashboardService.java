package com.example.dorm.service;

import com.example.dorm.mapper.DashboardMapper;
import com.example.dorm.vo.ApartmentOccupancyVO;
import com.example.dorm.vo.DashboardSummaryVO;
import com.example.dorm.vo.NameValueVO;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 统计看板服务
 */
@Service
public class DashboardService {

    private final DashboardMapper dashboardMapper;

    public DashboardService(DashboardMapper dashboardMapper) {
        this.dashboardMapper = dashboardMapper;
    }

    public DashboardSummaryVO summary() {
        DashboardSummaryVO vo = dashboardMapper.selectSummary();
        if (vo == null) {
            vo = new DashboardSummaryVO();
        }
        long total = vo.getTotalBeds();
        long occupied = vo.getOccupiedBeds();
        vo.setFreeBeds(total - occupied);
        vo.setOccupancyRate(rate(occupied, total));
        return vo;
    }

    /** 各公寓入住率（ECharts 柱状图） */
    public List<ApartmentOccupancyVO> occupancyByApartment() {
        List<ApartmentOccupancyVO> list = dashboardMapper.selectOccupancyByApartment();
        list.forEach(v -> v.setOccupancyRate(rate(v.getOccupiedBeds(), v.getTotalBeds())));
        return list;
    }

    /** 男女入住分布（ECharts 饼图） */
    public List<NameValueVO> genderDistribution() {
        return dashboardMapper.selectGenderDistribution();
    }

    /** 民族分布（ECharts 饼图，可选） */
    public List<NameValueVO> ethnicityDistribution() {
        return dashboardMapper.selectEthnicityDistribution();
    }

    private double rate(long part, long total) {
        if (total <= 0) {
            return 0D;
        }
        return Math.round(part * 10000D / total) / 100D;
    }
}
