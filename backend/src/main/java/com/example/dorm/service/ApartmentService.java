package com.example.dorm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.dorm.common.BizException;
import com.example.dorm.common.PageResult;
import com.example.dorm.dto.ApartmentQuery;
import com.example.dorm.dto.ApartmentSaveRequest;
import com.example.dorm.entity.Apartment;
import com.example.dorm.entity.Room;
import com.example.dorm.mapper.ApartmentMapper;
import com.example.dorm.mapper.RoomMapper;
import com.example.dorm.vo.ApartmentVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 公寓楼管理服务
 */
@Service
public class ApartmentService {

    private final ApartmentMapper apartmentMapper;
    private final RoomMapper roomMapper;
    private final OperationLogService operationLogService;

    public ApartmentService(ApartmentMapper apartmentMapper, RoomMapper roomMapper,
                            OperationLogService operationLogService) {
        this.apartmentMapper = apartmentMapper;
        this.roomMapper = roomMapper;
        this.operationLogService = operationLogService;
    }

    public PageResult<ApartmentVO> page(ApartmentQuery q) {
        Page<ApartmentVO> page = new Page<>(q.getPage(), q.getSize());
        return PageResult.of(apartmentMapper.selectApartmentPage(page, q));
    }

    public ApartmentVO detail(Long id) {
        ApartmentVO vo = apartmentMapper.selectApartmentDetail(id);
        if (vo == null) {
            throw new BizException("公寓楼不存在（id=" + id + "）");
        }
        return vo;
    }

    public List<ApartmentVO> listAll() {
        return apartmentMapper.selectAllForSelect();
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(ApartmentSaveRequest req) {
        Long exists = apartmentMapper.selectCount(new LambdaQueryWrapper<Apartment>()
                .eq(Apartment::getApartmentNo, req.getApartmentNo().trim()));
        if (exists != null && exists > 0) {
            throw new BizException("新增失败：公寓楼号 " + req.getApartmentNo() + " 已存在");
        }
        Apartment entity = new Apartment();
        entity.setApartmentNo(req.getApartmentNo().trim());
        entity.setName(req.getName().trim());
        entity.setFloors(req.getFloors());
        entity.setRoomsCount(0);
        entity.setGenderType(req.getGenderType());
        entity.setOpenDate(req.getOpenDate());
        entity.setAddress(req.getAddress());
        entity.setStatus(hasText(req.getStatus()) ? req.getStatus() : "正常");
        apartmentMapper.insert(entity);
        operationLogService.record("新增公寓楼", "APARTMENT", entity.getId(),
                String.format("新增公寓楼 %s %s（%s，%d 层）", entity.getApartmentNo(),
                        entity.getName(), entity.getGenderType(), entity.getFloors()));
        return entity.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ApartmentSaveRequest req) {
        Apartment old = apartmentMapper.selectById(id);
        if (old == null) {
            throw new BizException("公寓楼不存在（id=" + id + "）");
        }
        Long dup = apartmentMapper.selectCount(new LambdaQueryWrapper<Apartment>()
                .eq(Apartment::getApartmentNo, req.getApartmentNo().trim())
                .ne(Apartment::getId, id));
        if (dup != null && dup > 0) {
            throw new BizException("修改失败：公寓楼号 " + req.getApartmentNo() + " 已被占用");
        }
        // 性别类型变更会影响已有入住学生的合法性，这里做一次前置校验
        if (!java.util.Objects.equals(old.getGenderType(), req.getGenderType())
                && !"混合".equals(req.getGenderType())) {
            List<Room> rooms = roomMapper.selectList(new LambdaQueryWrapper<Room>()
                    .eq(Room::getApartmentId, id));
            long occupied = rooms.stream().mapToLong(r -> r.getOccupiedCount() == null ? 0 : r.getOccupiedCount()).sum();
            if (occupied > 0) {
                throw new BizException("修改失败：该公寓楼已有 " + occupied
                        + " 名学生入住，不能把性别类型改为「" + req.getGenderType() + "」，请先清空入住学生");
            }
        }

        LambdaUpdateWrapper<Apartment> uw = new LambdaUpdateWrapper<>();
        uw.eq(Apartment::getId, id)
                .set(Apartment::getApartmentNo, req.getApartmentNo().trim())
                .set(Apartment::getName, req.getName().trim())
                .set(Apartment::getFloors, req.getFloors())
                .set(Apartment::getGenderType, req.getGenderType())
                .set(Apartment::getOpenDate, req.getOpenDate())
                .set(Apartment::getAddress, req.getAddress())
                .set(Apartment::getStatus, hasText(req.getStatus()) ? req.getStatus() : "正常");
        apartmentMapper.update(null, uw);
        operationLogService.record("修改公寓楼", "APARTMENT", id,
                String.format("修改公寓楼 %s %s", req.getApartmentNo(), req.getName()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Apartment old = apartmentMapper.selectById(id);
        if (old == null) {
            throw new BizException("公寓楼不存在（id=" + id + "）");
        }
        Long roomCount = roomMapper.selectCount(new LambdaQueryWrapper<Room>()
                .eq(Room::getApartmentId, id));
        if (roomCount != null && roomCount > 0) {
            throw new BizException("删除失败：该公寓楼下还有 " + roomCount + " 间寝室，请先删除寝室");
        }
        apartmentMapper.deleteById(id);
        operationLogService.record("删除公寓楼", "APARTMENT", id,
                String.format("删除公寓楼 %s %s", old.getApartmentNo(), old.getName()));
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
