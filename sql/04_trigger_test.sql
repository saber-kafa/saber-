-- ============================================================================
--  学生公寓寝室分配管理系统  ——  04 触发器测试用例
--  前置: 01_schema.sql、02_triggers.sql、03_data.sql 全部执行完毕
--
--  用法: 下面的语句默认被注释（以 -- 开头），因为它们大多会「故意报错」。
--        在 Navicat / MySQL Workbench / 命令行中，逐条去掉注释单独执行一条，
--        观察返回结果是否与「预期」一致。
--
--  基线数据（执行 03_data.sql 之后）:
--    room 1  A1-101  capacity 4  occupied 3   (张伟/李强/王磊)
--    room 2  A1-102  capacity 4  occupied 2   (赵敏/陈晨)
--    room 6  A2-101  capacity 4  occupied 2   (孙丽/周婷)
--    room 10 A3-101  capacity 4  occupied 2   (杨帆/罗丹)
--    student 6 刘洋(男/计科2302) 未分配     student 8 黄鹏(男/土木2302) 未分配
--    student 12 郑爽(女/英语2302) 未分配    student 13 冯雪(女/汉文2301) 未分配
-- ============================================================================

USE `dorm_db`;

-- 每次测试前先看基线
SELECT `id`, `room_no`, `capacity`, `occupied_count`, `capacity` - `occupied_count` AS `free`
  FROM `room` ORDER BY `id`;


-- ===========================================================================
-- 用例 1：容量不足 —— 寝室满员后继续安排学生
--   1.2（UPDATE 路径）预期: ERROR 1644 (45000): 调整失败：目标寝室床位已满，没有可用空床
--   1.3（INSERT 路径）预期: ERROR 1644 (45000): 入住失败：寝室床位已满，没有可用空床
-- ===========================================================================
-- 1.1 先把刘洋安排进 A1-101 的 4 号床（这时 3/4 -> 4/4，应当成功）
-- UPDATE `student` SET `room_id` = 1, `apartment_id` = 1, `bed_no` = 4, `status` = '已入住' WHERE `id` = 6;
-- 1.2 再试图把黄鹏塞进 A1-101（已满），应当报错
-- UPDATE `student` SET `room_id` = 1, `apartment_id` = 1, `bed_no` = 1, `status` = '已入住' WHERE `id` = 8;
-- 1.3 直接 INSERT 一个满员寝室的学生，同样报错
-- INSERT INTO `student` (`student_no`, `name`, `gender`, `ethnicity`, `major`, `class_name`, `apartment_id`, `room_id`, `bed_no`, `status`)
-- VALUES ('2023999', '测试满员', '男', '汉族', '软件工程', '软工2301', 1, 1, 2, '已入住');
-- 1.4 校验：A1-101 的 occupied_count 必须为 4，不能超过 capacity
-- SELECT `id`, `capacity`, `occupied_count` FROM `room` WHERE `id` = 1;
-- 1.5 还原
-- UPDATE `student` SET `status` = '未分配' WHERE `id` = 6;
-- SELECT `id`, `capacity`, `occupied_count` FROM `room` WHERE `id` = 1;   -- 期望回到 3


-- ===========================================================================
-- 用例 2：性别不匹配 —— 女生安排进男生公寓（A1 gender_type = '男'）
--   预期: ERROR 1644 (45000): 调整失败：学生性别与该公寓的性别类型不匹配
--   （若用 INSERT 新增学生则为「入住失败：学生性别与该公寓的性别类型不匹配」）
-- ===========================================================================
-- UPDATE `student` SET `room_id` = 3, `apartment_id` = 1, `bed_no` = 1, `status` = '已入住' WHERE `id` = 12;
-- 校验：郑爽仍然是「未分配」，room 3 的 occupied_count 仍为 0
-- SELECT `id`, `name`, `status`, `room_id` FROM `student` WHERE `id` = 12;
-- SELECT `id`, `occupied_count` FROM `room` WHERE `id` = 3;
-- 反例（应当成功）：混合公寓 A3-102 允许女生入住
-- UPDATE `student` SET `room_id` = 11, `apartment_id` = 3, `bed_no` = 1, `status` = '已入住' WHERE `id` = 12;
-- SELECT `id`, `capacity`, `occupied_count` FROM `room` WHERE `id` = 11;  -- 期望 0 -> 1
-- UPDATE `student` SET `status` = '退宿' WHERE `id` = 12;                  -- 还原并释放床位
-- SELECT `id`, `capacity`, `occupied_count` FROM `room` WHERE `id` = 11;  -- 期望 1 -> 0


-- ===========================================================================
-- 用例 3：床位重复占用
--   预期: ERROR 1644 (45000): 调整失败：该床位已被其他学生占用
-- ===========================================================================
-- 李强当前在 A1-101 的 2 号床，把王磊改到 2 号床
-- UPDATE `student` SET `bed_no` = 2 WHERE `id` = 3;
-- 床位号越界（A1-101 只有 4 个床位）
-- UPDATE `student` SET `bed_no` = 9 WHERE `id` = 3;
-- 预期: 调整失败：床位号超出该寝室的可住人数范围


-- ===========================================================================
-- 用例 4：重复有效分配 —— 同一学生不允许两条 ACTIVE 分配记录
--   预期: ERROR 1644 (45000): 分配失败：该学生已存在有效分配记录，请先办理退宿或调宿
-- ===========================================================================
-- 张伟(id=1) 已有一条 ACTIVE 记录
-- INSERT INTO `allocation_record` (`student_id`, `apartment_id`, `room_id`, `bed_no`, `allocation_type`, `allocated_by`, `status`)
-- VALUES (1, 1, 3, 1, 'MANUAL', 'admin', 'ACTIVE');
-- 校验：张伟的 ACTIVE 记录仍然只有 1 条
-- SELECT COUNT(*) FROM `allocation_record` WHERE `student_id` = 1 AND `status` = 'ACTIVE';


-- ===========================================================================
-- 用例 5：分配记录容量校验（触发器 6 的第二段逻辑）
--   预期: ERROR 1644 (45000): 分配失败：寝室容量不足，已无空余床位
-- ===========================================================================
-- 先把 A1-101 填满：刘洋入住（4/4）
-- UPDATE `student` SET `room_id` = 1, `apartment_id` = 1, `bed_no` = 4, `status` = '已入住' WHERE `id` = 6;
-- 再给黄鹏写一条指向 A1-101 的 ACTIVE 分配记录 -> 报错
-- INSERT INTO `allocation_record` (`student_id`, `apartment_id`, `room_id`, `bed_no`, `allocation_type`, `allocated_by`, `status`)
-- VALUES (8, 1, 1, 1, 'MANUAL', 'admin', 'ACTIVE');
-- 还原
-- UPDATE `student` SET `status` = '未分配' WHERE `id` = 6;


-- ===========================================================================
-- 用例 6：删除学生释放床位（触发器 5）
--   基线: room 2 (A1-102) occupied_count = 2（赵敏 id=4、陈晨 id=5）
--   预期: 删除陈晨后 occupied_count 变为 1；不会出现负数
-- ===========================================================================
-- DELETE FROM `student` WHERE `id` = 5;
-- SELECT `id`, `capacity`, `occupied_count` FROM `room` WHERE `id` = 2;   -- 期望 1
-- 还原（重新插入陈晨，occupied_count 回到 2）
-- INSERT INTO `student` (`id`, `student_no`, `name`, `gender`, `ethnicity`, `major`, `class_name`, `phone`, `apartment_id`, `room_id`, `bed_no`, `status`)
-- VALUES (5, '2023005', '陈晨', '男', '苗族', '网络工程', '网工2301', '13800000005', 1, 2, 2, '已入住');
-- INSERT INTO `allocation_record` (`student_id`, `apartment_id`, `room_id`, `bed_no`, `allocation_type`, `allocated_by`, `remark`)
-- VALUES (5, 1, 2, 2, 'MANUAL', 'admin', '恢复测试数据');


-- ===========================================================================
-- 用例 7：换寝 —— 旧寝室 -1、新寝室 +1（触发器 4）
--   基线: room 1 occupied 3，room 3 occupied 0
--   预期: 张伟从 A1-101 换到 A1-201 后，room 1 = 2，room 3 = 1
-- ===========================================================================
-- UPDATE `student` SET `room_id` = 3, `apartment_id` = 1, `bed_no` = 1 WHERE `id` = 1;
-- SELECT `id`, `occupied_count` FROM `room` WHERE `id` IN (1, 3);
-- 换回
-- UPDATE `student` SET `room_id` = 1, `apartment_id` = 1, `bed_no` = 1 WHERE `id` = 1;
-- SELECT `id`, `occupied_count` FROM `room` WHERE `id` IN (1, 3);


-- ===========================================================================
-- 用例 8：退宿 —— status 改为「退宿」，触发器自动清空寝室并释放床位
--   基线: 李强(id=2) 在 room 1（occupied 3）
--   预期: 更新后 student.room_id / apartment_id / bed_no 全部为 NULL，room 1 = 2
-- ===========================================================================
-- UPDATE `student` SET `status` = '退宿' WHERE `id` = 2;
-- SELECT `id`, `name`, `status`, `apartment_id`, `room_id`, `bed_no` FROM `student` WHERE `id` = 2;
-- SELECT `id`, `occupied_count` FROM `room` WHERE `id` = 1;
-- 结束该学生的 ACTIVE 分配记录（退宿业务需要）
-- UPDATE `allocation_record` SET `status` = 'ENDED' WHERE `student_id` = 2 AND `status` = 'ACTIVE';
-- 还原
-- UPDATE `student` SET `status` = '已入住', `room_id` = 1, `apartment_id` = 1, `bed_no` = 2 WHERE `id` = 2;
-- UPDATE `allocation_record` SET `status` = 'ACTIVE' WHERE `student_id` = 2 AND `allocation_type` = 'MANUAL' ORDER BY `id` DESC LIMIT 1;


-- ===========================================================================
-- 用例 9：修改寝室可住人数不能小于已住人数（触发器 7）
--   基线: room 1 capacity 4 / occupied 3
--   预期: 把 capacity 改成 2 -> ERROR 1644 (45000): 保存失败：可住人数不能小于当前已住人数，请先调整学生寝室
-- ===========================================================================
-- UPDATE `room` SET `capacity` = 2 WHERE `id` = 1;
-- 合法操作（capacity 3，等于当前已住人数）
-- UPDATE `room` SET `capacity` = 3 WHERE `id` = 1;
-- SELECT `id`, `capacity`, `occupied_count` FROM `room` WHERE `id` = 1;
-- UPDATE `room` SET `capacity` = 4 WHERE `id` = 1;   -- 还原


-- ===========================================================================
-- 用例 10：住宿费用变更自动记录日志（触发器 8）
--   预期: room_fee_log 新增一行 old_fee=1300.00 -> new_fee=1500.00
-- ===========================================================================
-- UPDATE `room` SET `fee` = 1500.00 WHERE `id` = 3;
-- SELECT * FROM `room_fee_log` WHERE `room_id` = 3 ORDER BY `id` DESC;
-- UPDATE `room` SET `fee` = 1300.00 WHERE `id` = 3;   -- 还原（会再产生一条日志，属正常）
-- 注意：仅修改费用以外的字段（如电话）不会产生费用日志
-- UPDATE `room` SET `phone` = '010-99999999' WHERE `id` = 3;
-- SELECT COUNT(*) FROM `room_fee_log` WHERE `room_id` = 3;


-- ===========================================================================
-- 用例 11：寝室状态 / 公寓状态校验
--   基线: room 5 (A1-301) 状态为「维修」
--   预期: ERROR 1644 (45000): 调整失败：该寝室当前不可用（维修或停用）
-- ===========================================================================
-- UPDATE `student` SET `room_id` = 5, `apartment_id` = 1, `bed_no` = 1, `status` = '已入住' WHERE `id` = 8;
-- 把公寓停用后，再把学生安排进该公寓的可用寝室
-- UPDATE `apartment` SET `status` = '停用' WHERE `id` = 1;
-- 预期: ERROR 1644 (45000): 调整失败：该公寓楼已停用，无法安排入住
-- UPDATE `student` SET `room_id` = 3, `apartment_id` = 1, `bed_no` = 1, `status` = '已入住' WHERE `id` = 8;
-- UPDATE `apartment` SET `status` = '正常' WHERE `id` = 1;   -- 还原


-- ===========================================================================
-- 全局一致性自检（任何时候都可以执行，必须全部为 0 行才健康）
-- ===========================================================================
SELECT r.`id`,
       CONCAT(a.`apartment_no`, '-', r.`room_no`) AS `寝室`,
       r.`capacity`,
       r.`occupied_count`,
       (SELECT COUNT(*) FROM `student` s WHERE s.`room_id` = r.`id` AND s.`status` = '已入住') AS `实际入住`
  FROM `room` r
  JOIN `apartment` a ON a.`id` = r.`apartment_id`
 WHERE r.`occupied_count` <> (SELECT COUNT(*) FROM `student` s WHERE s.`room_id` = r.`id` AND s.`status` = '已入住');

-- 检查是否存在「学生性别与公寓性别类型冲突」的脏数据
SELECT s.`id`, s.`name`, s.`gender`, a.`gender_type`
  FROM `student` s
  JOIN `room` r ON r.`id` = s.`room_id`
  JOIN `apartment` a ON a.`id` = r.`apartment_id`
 WHERE a.`gender_type` <> '混合' AND a.`gender_type` <> s.`gender`;
