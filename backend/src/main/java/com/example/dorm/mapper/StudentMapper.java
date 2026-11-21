package com.example.dorm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.dto.StudentQuery;
import com.example.dorm.entity.Student;
import com.example.dorm.vo.StudentVO;
import org.apache.ibatis.annotations.Param;

/**
 * 学生 Mapper
 */
public interface StudentMapper extends BaseMapper<Student> {

    /** 分页查询（联表带出公寓、寝室名称） */
    IPage<StudentVO> selectStudentPage(Page<StudentVO> page, @Param("q") StudentQuery query);

    /** 查详情 */
    StudentVO selectStudentDetail(@Param("id") Long id);

    /**
     * 更新学生的寝室信息（允许把 room_id / apartment_id / bed_no 显式置为 NULL，
     * MyBatis-Plus 的 updateById 默认忽略 null 字段，因此这里用自定义 SQL）
     */
    int updateDorm(@Param("id") Long id,
                   @Param("apartmentId") Long apartmentId,
                   @Param("roomId") Long roomId,
                   @Param("bedNo") Integer bedNo,
                   @Param("status") String status);
}
