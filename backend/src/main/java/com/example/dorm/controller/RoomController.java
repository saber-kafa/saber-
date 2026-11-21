package com.example.dorm.controller;

import com.example.dorm.common.PageResult;
import com.example.dorm.common.Result;
import com.example.dorm.dto.RoomQuery;
import com.example.dorm.dto.RoomSaveRequest;
import com.example.dorm.security.RequireRole;
import com.example.dorm.service.RoomService;
import com.example.dorm.vo.RoomVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 公寓寝室管理
 */
@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    /** 分页查询：支持按公寓、楼层、状态、是否有空床筛选 */
    @GetMapping
    public Result<PageResult<RoomVO>> page(@Valid RoomQuery query) {
        return Result.ok(roomService.page(query));
    }

    /** 可用寝室（含空床号），供分配时选择 */
    @GetMapping("/available")
    public Result<List<RoomVO>> available(@RequestParam(required = false) Long apartmentId,
                                          @RequestParam(required = false) String gender) {
        return Result.ok(roomService.available(apartmentId, gender));
    }

    @GetMapping("/{id}")
    public Result<RoomVO> detail(@PathVariable Long id) {
        return Result.ok(roomService.detail(id));
    }

    @PostMapping
    @RequireRole("ADMIN")
    public Result<Long> create(@Valid @RequestBody RoomSaveRequest request) {
        return Result.ok("新增成功", roomService.create(request));
    }

    @PutMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoomSaveRequest request) {
        roomService.update(id, request);
        return Result.ok("修改成功", null);
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public Result<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return Result.ok("删除成功", null);
    }
}
