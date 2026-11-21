package com.example.dorm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.dto.ApartmentQuery;
import com.example.dorm.entity.Apartment;
import com.example.dorm.vo.ApartmentVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 公寓楼 Mapper
 */
public interface ApartmentMapper extends BaseMapper<Apartment> {

    IPage<ApartmentVO> selectApartmentPage(Page<ApartmentVO> page, @Param("q") ApartmentQuery query);

    ApartmentVO selectApartmentDetail(@Param("id") Long id);

    List<ApartmentVO> selectAllForSelect();

    /** 重算并同步 rooms_count 冗余字段 */
    int updateRoomsCount(@Param("apartmentId") Long apartmentId);
}
