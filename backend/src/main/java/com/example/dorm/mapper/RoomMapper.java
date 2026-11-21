package com.example.dorm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.dto.RoomQuery;
import com.example.dorm.entity.Room;
import com.example.dorm.vo.RoomVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 寝室 Mapper
 */
public interface RoomMapper extends BaseMapper<Room> {

    /** 分页查询（联表带出公寓信息、空床数） */
    IPage<RoomVO> selectRoomPage(Page<RoomVO> page, @Param("q") RoomQuery query);

    /** 查详情 */
    RoomVO selectRoomDetail(@Param("id") Long id);

    /**
     * 查询可用寝室（状态可用、公寓正常、还有空床，并按性别过滤）
     */
    List<RoomVO> selectAvailableRooms(@Param("apartmentId") Long apartmentId,
                                      @Param("gender") String gender);

    /** 行锁：分配时先锁住寝室，避免并发超卖床位 */
    @Select("SELECT * FROM room WHERE id = #{id} FOR UPDATE")
    Room selectForUpdate(@Param("id") Long id);

    /** 全部可用寝室（自动分配用，一次取出） */
    @Select("SELECT r.* FROM room r JOIN apartment a ON a.id = r.apartment_id "
            + "WHERE r.status = '可用' AND a.status = '正常' ORDER BY r.apartment_id, r.floor_no, r.room_no")
    List<Room> selectAllUsableRooms();
}
