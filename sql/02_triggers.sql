-- ============================================================================
--  学生公寓寝室分配管理系统  ——  02 数据库触发器（核心业务规则落地）
--  依赖: 01_schema.sql 已执行
--  约定: 所有业务异常统一 SIGNAL SQLSTATE '45000' + 中文 MESSAGE_TEXT
--        后端 GlobalExceptionHandler 捕获 SQLState=45000 并原样返回中文提示
--  数量: 8 个触发器
--    1) trg_student_before_insert        学生入住前：容量 / 性别 / 寝室状态 / 床位校验
--    2) trg_student_before_update        学生换寝前：同一套校验（排除自身床位冲突）
--    3) trg_student_after_insert         学生入住后：room.occupied_count + 1
--    4) trg_student_after_update         学生换寝后：旧寝室 -1、新寝室 +1
--    5) trg_student_after_delete         学生删除后：释放床位 -1（不小于 0）
--    6) trg_allocation_before_insert     分配记录写入前：禁止重复有效分配 + 容量校验
--    7) trg_room_before_update           寝室容量修改前：不得小于已住人数
--    8) trg_room_after_update_fee        寝室费用修改后：自动写 room_fee_log
--  防递归说明: 本脚本中没有任何触发器去修改 student 表，trg_student_after_update 只更新
--              room 表，room 的触发器只写 room_fee_log，不存在环状触发链。
-- ============================================================================

USE `dorm_db`;

DROP TRIGGER IF EXISTS `trg_student_before_insert`;
DROP TRIGGER IF EXISTS `trg_student_before_update`;
DROP TRIGGER IF EXISTS `trg_student_after_insert`;
DROP TRIGGER IF EXISTS `trg_student_after_update`;
DROP TRIGGER IF EXISTS `trg_student_after_delete`;
DROP TRIGGER IF EXISTS `trg_allocation_before_insert`;
DROP TRIGGER IF EXISTS `trg_room_before_update`;
DROP TRIGGER IF EXISTS `trg_room_after_update_fee`;


-- ----------------------------------------------------------------------------
-- 触发器 1：学生入住前校验（INSERT）
--   ① room_id 不为空时，寝室必须存在
--   ② 寝室必须属于 apartment_id 指定的公寓（apartment_id 为空则自动补齐）
--   ③ 公寓必须为「正常」、寝室必须为「可用」
--   ④ occupied_count < capacity，否则容量不足
--   ⑤ 学生性别必须匹配公寓 gender_type（混合公寓除外）
--   ⑥ 床位号必须在 1..capacity 内，且该床位未被同寝室其他人占用
--   ⑦ room_id 为空时，床位号、公寓号一并清空（保证数据一致）
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_student_before_insert`
    BEFORE INSERT
    ON `student`
    FOR EACH ROW
BEGIN
    DECLARE v_cnt             INT DEFAULT 0;
    DECLARE v_room_apartment  BIGINT UNSIGNED DEFAULT NULL;
    DECLARE v_room_status     VARCHAR(10) DEFAULT NULL;
    DECLARE v_capacity        INT DEFAULT 0;
    DECLARE v_occupied        INT DEFAULT 0;
    DECLARE v_gender_type     VARCHAR(10) DEFAULT NULL;
    DECLARE v_apartment_status VARCHAR(10) DEFAULT NULL;
    DECLARE v_bed_used        INT DEFAULT 0;

    IF NEW.room_id IS NOT NULL THEN
        -- ① 寝室是否存在（用 COUNT 避免 SELECT INTO 无数据时产生 1329 警告）
        SELECT COUNT(*) INTO v_cnt FROM `room` WHERE `id` = NEW.room_id;
        IF v_cnt = 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：指定的寝室不存在';
        END IF;

        SELECT r.apartment_id, r.status, r.capacity, r.occupied_count, a.gender_type, a.status
          INTO v_room_apartment, v_room_status, v_capacity, v_occupied, v_gender_type, v_apartment_status
          FROM `room` r
          JOIN `apartment` a ON a.id = r.apartment_id
         WHERE r.id = NEW.room_id;

        -- ② 公寓号一致性校验（为空自动补齐）
        IF NEW.apartment_id IS NULL THEN
            SET NEW.apartment_id = v_room_apartment;
        ELSEIF NEW.apartment_id <> v_room_apartment THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：该寝室不属于指定的公寓楼';
        END IF;

        -- ③ 公寓 / 寝室状态校验
        IF v_apartment_status <> '正常' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：该公寓楼已停用，无法安排入住';
        END IF;
        IF v_room_status <> '可用' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：该寝室当前不可用（维修或停用）';
        END IF;

        -- ④ 容量校验
        IF v_occupied >= v_capacity THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：寝室床位已满，没有可用空床';
        END IF;

        -- ⑤ 性别校验（混合公寓不限）
        IF v_gender_type <> '混合' AND v_gender_type <> NEW.gender THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：学生性别与该公寓的性别类型不匹配';
        END IF;

        -- ⑥ 床位号校验
        IF NEW.bed_no IS NOT NULL THEN
            IF NEW.bed_no < 1 OR NEW.bed_no > v_capacity THEN
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：床位号超出该寝室的可住人数范围';
            END IF;
            SELECT COUNT(*) INTO v_bed_used
              FROM `student`
             WHERE `room_id` = NEW.room_id
               AND `bed_no` = NEW.bed_no
               AND `status` = '已入住';
            IF v_bed_used > 0 THEN
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '入住失败：该床位已被其他学生占用';
            END IF;
        END IF;
    ELSE
        -- ⑦ 未分配寝室时清空床位与公寓，避免出现「有公寓无寝室」的脏数据
        SET NEW.bed_no = NULL;
        SET NEW.apartment_id = NULL;
    END IF;
END$$

DELIMITER ;


-- ----------------------------------------------------------------------------
-- 触发器 2：学生换寝前校验（UPDATE）
--   与触发器 1 规则一致，额外做两件事：
--   ① 床位冲突检查排除「学生自己」（id <> NEW.id）
--   ② 状态改为「退宿」时强制清空 room_id / apartment_id / bed_no，
--      之后由触发器 4 让旧寝室 occupied_count - 1，实现「退宿即释放床位」
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_student_before_update`
    BEFORE UPDATE
    ON `student`
    FOR EACH ROW
BEGIN
    DECLARE v_cnt              INT DEFAULT 0;
    DECLARE v_room_apartment   BIGINT UNSIGNED DEFAULT NULL;
    DECLARE v_room_status      VARCHAR(10) DEFAULT NULL;
    DECLARE v_capacity         INT DEFAULT 0;
    DECLARE v_occupied         INT DEFAULT 0;
    DECLARE v_gender_type      VARCHAR(10) DEFAULT NULL;
    DECLARE v_apartment_status VARCHAR(10) DEFAULT NULL;
    DECLARE v_bed_used         INT DEFAULT 0;

    -- ② 退宿：清除寝室占用信息
    IF NEW.status = '退宿' THEN
        SET NEW.room_id = NULL;
        SET NEW.apartment_id = NULL;
        SET NEW.bed_no = NULL;
    END IF;

    -- 状态兜底：没有寝室不能是「已入住」
    IF NEW.room_id IS NULL AND NEW.status = '已入住' THEN
        SET NEW.status = '未分配';
    END IF;

    IF NEW.room_id IS NOT NULL THEN
        SELECT COUNT(*) INTO v_cnt FROM `room` WHERE `id` = NEW.room_id;
        IF v_cnt = 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：指定的寝室不存在';
        END IF;

        SELECT r.apartment_id, r.status, r.capacity, r.occupied_count, a.gender_type, a.status
          INTO v_room_apartment, v_room_status, v_capacity, v_occupied, v_gender_type, v_apartment_status
          FROM `room` r
          JOIN `apartment` a ON a.id = r.apartment_id
         WHERE r.id = NEW.room_id;

        IF NEW.apartment_id IS NULL THEN
            SET NEW.apartment_id = v_room_apartment;
        ELSEIF NEW.apartment_id <> v_room_apartment THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：该寝室不属于指定的公寓楼';
        END IF;

        IF v_apartment_status <> '正常' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：该公寓楼已停用，无法安排入住';
        END IF;
        IF v_room_status <> '可用' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：该寝室当前不可用（维修或停用）';
        END IF;

        -- 换到新寝室才需要判断容量；留在原寝室不变则跳过
        IF NOT (NEW.room_id <=> OLD.room_id) THEN
            IF v_occupied >= v_capacity THEN
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：目标寝室床位已满，没有可用空床';
            END IF;
        END IF;

        IF v_gender_type <> '混合' AND v_gender_type <> NEW.gender THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：学生性别与该公寓的性别类型不匹配';
        END IF;

        IF NEW.bed_no IS NOT NULL THEN
            IF NEW.bed_no < 1 OR NEW.bed_no > v_capacity THEN
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：床位号超出该寝室的可住人数范围';
            END IF;
            SELECT COUNT(*) INTO v_bed_used
              FROM `student`
             WHERE `room_id` = NEW.room_id
               AND `bed_no` = NEW.bed_no
               AND `status` = '已入住'
               AND `id` <> NEW.id;
            IF v_bed_used > 0 THEN
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '调整失败：该床位已被其他学生占用';
            END IF;
        END IF;
    ELSE
        SET NEW.bed_no = NULL;
        SET NEW.apartment_id = NULL;
    END IF;
END$$

DELIMITER ;


-- ----------------------------------------------------------------------------
-- 触发器 3：学生入住后，寝室已住人数 +1（INSERT AFTER）
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_student_after_insert`
    AFTER INSERT
    ON `student`
    FOR EACH ROW
BEGIN
    IF NEW.room_id IS NOT NULL THEN
        UPDATE `room`
           SET `occupied_count` = `occupied_count` + 1
         WHERE `id` = NEW.room_id;
    END IF;
END$$

DELIMITER ;


-- ----------------------------------------------------------------------------
-- 触发器 4：学生换寝 / 退宿后，旧寝室已住人数 -1，新寝室 +1（UPDATE AFTER）
--   只在 room_id 真正发生变化时执行，避免普通编辑（改名/电话）误改计数
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_student_after_update`
    AFTER UPDATE
    ON `student`
    FOR EACH ROW
BEGIN
    IF NOT (NEW.room_id <=> OLD.room_id) THEN
        IF OLD.room_id IS NOT NULL THEN
            UPDATE `room`
               SET `occupied_count` = GREATEST(`occupied_count` - 1, 0)
             WHERE `id` = OLD.room_id;
        END IF;
        IF NEW.room_id IS NOT NULL THEN
            UPDATE `room`
               SET `occupied_count` = `occupied_count` + 1
             WHERE `id` = NEW.room_id;
        END IF;
    END IF;
END$$

DELIMITER ;


-- ----------------------------------------------------------------------------
-- 触发器 5：学生被删除后释放床位（DELETE AFTER）
--   注意：学生退宿请走 UPDATE（status='退宿'），DELETE 只用于彻底删除学生档案
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_student_after_delete`
    AFTER DELETE
    ON `student`
    FOR EACH ROW
BEGIN
    IF OLD.room_id IS NOT NULL THEN
        UPDATE `room`
           SET `occupied_count` = GREATEST(`occupied_count` - 1, 0)
         WHERE `id` = OLD.room_id;
    END IF;
END$$

DELIMITER ;


-- ----------------------------------------------------------------------------
-- 触发器 6：分配记录写入前校验（INSERT BEFORE）
--   ① 同一学生不允许存在多条 status='ACTIVE' 的有效分配记录
--   ② ACTIVE 记录对应的寝室必须存在且剩余容量 > 0
--   ③ CHECKOUT（退宿）记录不需要容量校验，它是对历史床位的释放说明
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_allocation_before_insert`
    BEFORE INSERT
    ON `allocation_record`
    FOR EACH ROW
BEGIN
    DECLARE v_active   INT DEFAULT 0;
    DECLARE v_cnt      INT DEFAULT 0;
    DECLARE v_capacity INT DEFAULT 0;
    DECLARE v_occupied INT DEFAULT 0;

    IF NEW.status = 'ACTIVE' THEN
        -- ① 重复有效分配校验
        SELECT COUNT(*) INTO v_active
          FROM `allocation_record`
         WHERE `student_id` = NEW.student_id
           AND `status` = 'ACTIVE';
        IF v_active > 0 THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '分配失败：该学生已存在有效分配记录，请先办理退宿或调宿';
        END IF;

        -- ② 容量校验
        IF NEW.room_id IS NOT NULL THEN
            SELECT COUNT(*) INTO v_cnt FROM `room` WHERE `id` = NEW.room_id;
            IF v_cnt = 0 THEN
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '分配失败：指定的寝室不存在';
            END IF;

            SELECT `capacity`, `occupied_count` INTO v_capacity, v_occupied
              FROM `room` WHERE `id` = NEW.room_id;

            IF v_capacity <= v_occupied THEN
                SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '分配失败：寝室容量不足，已无空余床位';
            END IF;
        END IF;
    END IF;
END$$

DELIMITER ;


-- ----------------------------------------------------------------------------
-- 触发器 7：寝室可住人数修改校验（UPDATE BEFORE）
--   新的 capacity 不得小于当前 occupied_count，也不得为负数；
--   同时禁止把 occupied_count 直接改到超过 capacity。
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_room_before_update`
    BEFORE UPDATE
    ON `room`
    FOR EACH ROW
BEGIN
    IF NEW.occupied_count < 0 THEN
        SET NEW.occupied_count = 0;
    END IF;

    IF NEW.capacity < 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '保存失败：可住人数不能为负数';
    END IF;

    IF NEW.capacity < NEW.occupied_count THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '保存失败：可住人数不能小于当前已住人数，请先调整学生寝室';
    END IF;

    IF NEW.occupied_count > NEW.capacity THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '保存失败：已住人数不能超过可住人数';
    END IF;
END$$

DELIMITER ;


-- ----------------------------------------------------------------------------
-- 触发器 8：住宿费用变更自动记录日志（UPDATE AFTER）
--   仅当 fee 真正发生变化时写入 room_fee_log
-- ----------------------------------------------------------------------------
DELIMITER $$

CREATE TRIGGER `trg_room_after_update_fee`
    AFTER UPDATE
    ON `room`
    FOR EACH ROW
BEGIN
    IF NOT (OLD.fee <=> NEW.fee) THEN
        INSERT INTO `room_fee_log` (`room_id`, `old_fee`, `new_fee`, `changed_at`)
        VALUES (NEW.id, OLD.fee, NEW.fee, NOW());
    END IF;
END$$

DELIMITER ;


-- 查看已创建的全部触发器
SELECT TRIGGER_NAME,
       EVENT_MANIPULATION AS `事件`,
       EVENT_OBJECT_TABLE AS `表`,
       ACTION_TIMING       AS `时机`
  FROM information_schema.TRIGGERS
 WHERE TRIGGER_SCHEMA = 'dorm_db'
 ORDER BY EVENT_OBJECT_TABLE, ACTION_TIMING;
