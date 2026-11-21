-- ============================================================================
--  学生公寓寝室分配管理系统  ——  01 数据库结构与初始化
--  DBMS : MySQL 8.0.X   (8.0.16+ 才会强制校验 CHECK 约束)
--  字符集: utf8mb4 / utf8mb4_general_ci
--  说明  : 本脚本可重复执行（先删表再建表），不会影响其他数据库
--  执行顺序: 01_schema.sql -> 02_triggers.sql -> 03_data.sql
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `dorm_db`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `dorm_db`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `room_fee_log`;
DROP TABLE IF EXISTS `operation_log`;
DROP TABLE IF EXISTS `allocation_record`;
DROP TABLE IF EXISTS `student`;
DROP TABLE IF EXISTS `room`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `apartment`;

SET FOREIGN_KEY_CHECKS = 1;


-- ----------------------------------------------------------------------------
-- 1. 公寓楼房基本信息表 apartment
-- ----------------------------------------------------------------------------
CREATE TABLE `apartment` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `apartment_no` VARCHAR(20)     NOT NULL                COMMENT '公寓楼号（唯一）',
    `name`         VARCHAR(50)     NOT NULL                COMMENT '公寓名称',
    `floors`       INT             NOT NULL DEFAULT 1      COMMENT '楼层数',
    `rooms_count`  INT             NOT NULL DEFAULT 0      COMMENT '房间数',
    `gender_type`  ENUM('男','女','混合') NOT NULL DEFAULT '混合' COMMENT '性别类型',
    `open_date`    DATE                     DEFAULT NULL   COMMENT '启用时间',
    `address`      VARCHAR(200)             DEFAULT NULL   COMMENT '地址',
    `status`       ENUM('正常','停用') NOT NULL DEFAULT '正常' COMMENT '状态',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_apartment_no` (`apartment_no`),
    KEY `idx_apartment_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '公寓楼房基本信息表';


-- ----------------------------------------------------------------------------
-- 2. 公寓寝室基本信息表 room
--    约束: apartment_id + room_no 唯一; occupied_count <= capacity (CHECK + 触发器双保险)
-- ----------------------------------------------------------------------------
CREATE TABLE `room` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `room_no`        VARCHAR(20)     NOT NULL                COMMENT '寝室号',
    `apartment_id`   BIGINT UNSIGNED NOT NULL                COMMENT '所属公寓 id',
    `floor_no`       INT             NOT NULL DEFAULT 1      COMMENT '楼层',
    `capacity`       INT             NOT NULL DEFAULT 4      COMMENT '可住人数',
    `occupied_count` INT             NOT NULL DEFAULT 0      COMMENT '已住人数（由触发器自动维护）',
    `fee`            DECIMAL(10, 2)  NOT NULL DEFAULT 0.00   COMMENT '住宿费用（元/学年）',
    `phone`          VARCHAR(20)              DEFAULT NULL   COMMENT '寝室联系电话',
    `status`         ENUM('可用','维修','停用') NOT NULL DEFAULT '可用' COMMENT '状态',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_apartment_room` (`apartment_id`, `room_no`),
    KEY `idx_room_status` (`status`),
    KEY `idx_room_floor` (`apartment_id`, `floor_no`),
    CONSTRAINT `fk_room_apartment` FOREIGN KEY (`apartment_id`) REFERENCES `apartment` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `chk_room_capacity` CHECK (`capacity` >= 0 AND `occupied_count` >= 0
        AND `occupied_count` <= `capacity`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '公寓寝室基本信息表';


-- ----------------------------------------------------------------------------
-- 3. 学生基本信息表 student
--    room_id / apartment_id 允许为 NULL（未分配寝室）
-- ----------------------------------------------------------------------------
CREATE TABLE `student` (
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `student_no`   VARCHAR(30)     NOT NULL                COMMENT '学号（唯一）',
    `name`         VARCHAR(50)     NOT NULL                COMMENT '姓名',
    `gender`       ENUM('男','女') NOT NULL                COMMENT '性别',
    `ethnicity`    VARCHAR(30)              DEFAULT '汉族' COMMENT '民族',
    `major`        VARCHAR(50)              DEFAULT NULL   COMMENT '专业',
    `class_name`   VARCHAR(50)              DEFAULT NULL   COMMENT '班级',
    `phone`        VARCHAR(20)              DEFAULT NULL   COMMENT '联系方式',
    `apartment_id` BIGINT UNSIGNED          DEFAULT NULL   COMMENT '公寓号',
    `room_id`      BIGINT UNSIGNED          DEFAULT NULL   COMMENT '寝室号',
    `bed_no`       INT                      DEFAULT NULL   COMMENT '床位号',
    `status`       ENUM('未分配','已入住','退宿') NOT NULL DEFAULT '未分配' COMMENT '状态',
    `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_student_no` (`student_no`),
    KEY `idx_student_name` (`name`),
    KEY `idx_student_class` (`class_name`),
    KEY `idx_student_major` (`major`),
    KEY `idx_student_room` (`room_id`),
    KEY `idx_student_status` (`status`),
    CONSTRAINT `fk_student_apartment` FOREIGN KEY (`apartment_id`) REFERENCES `apartment` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT `fk_student_room` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '学生基本信息表';


-- ----------------------------------------------------------------------------
-- 4. 寝室分配记录表 allocation_record
--    allocation_type: AUTO 自动分配 / MANUAL 手工分配 / ADJUST 调宿 / CHECKOUT 退宿
--    status: ACTIVE 有效 / ENDED 已结束
-- ----------------------------------------------------------------------------
CREATE TABLE `allocation_record` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `student_id`      BIGINT UNSIGNED NOT NULL                COMMENT '学生 id',
    `apartment_id`    BIGINT UNSIGNED          DEFAULT NULL   COMMENT '公寓 id',
    `room_id`         BIGINT UNSIGNED          DEFAULT NULL   COMMENT '寝室 id',
    `bed_no`          INT                      DEFAULT NULL   COMMENT '床位号',
    `allocation_type` ENUM('AUTO','MANUAL','ADJUST','CHECKOUT') NOT NULL DEFAULT 'MANUAL' COMMENT '分配类型',
    `allocated_by`    VARCHAR(50)              DEFAULT NULL   COMMENT '操作人',
    `allocated_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',
    `status`          ENUM('ACTIVE','ENDED') NOT NULL DEFAULT 'ACTIVE' COMMENT '状态',
    `remark`          VARCHAR(255)             DEFAULT NULL   COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_alloc_student` (`student_id`, `status`),
    KEY `idx_alloc_room` (`room_id`),
    KEY `idx_alloc_time` (`allocated_at`),
    CONSTRAINT `fk_alloc_student` FOREIGN KEY (`student_id`) REFERENCES `student` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_alloc_apartment` FOREIGN KEY (`apartment_id`) REFERENCES `apartment` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT `fk_alloc_room` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '寝室分配记录表（含调宿、退宿历史）';


-- ----------------------------------------------------------------------------
-- 5. 系统用户表 sys_user
--    role: ADMIN 管理员/公寓管理人员, TEACHER 负责教师
--    manage_classes: 教师负责的班级（英文逗号分隔，为空表示不限班级）
-- ----------------------------------------------------------------------------
CREATE TABLE `sys_user` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`       VARCHAR(50)     NOT NULL                COMMENT '登录账号（唯一）',
    `password_hash`  VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 密码摘要',
    `real_name`      VARCHAR(50)     NOT NULL                COMMENT '真实姓名',
    `role`           ENUM('ADMIN','TEACHER') NOT NULL DEFAULT 'ADMIN' COMMENT '角色',
    `manage_classes` VARCHAR(200)             DEFAULT NULL   COMMENT '负责班级，逗号分隔',
    `status`         TINYINT         NOT NULL DEFAULT 1      COMMENT '状态 1启用 0禁用',
    `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '系统用户表';


-- ----------------------------------------------------------------------------
-- 6. 操作日志表 operation_log
-- ----------------------------------------------------------------------------
CREATE TABLE `operation_log` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT UNSIGNED          DEFAULT NULL   COMMENT '操作人 id',
    `username`    VARCHAR(50)              DEFAULT NULL   COMMENT '操作人账号',
    `action`      VARCHAR(50)     NOT NULL                COMMENT '动作，如 新增学生/分配寝室',
    `target_type` VARCHAR(50)              DEFAULT NULL   COMMENT '目标对象类型',
    `target_id`   BIGINT UNSIGNED          DEFAULT NULL   COMMENT '目标对象 id',
    `detail`      VARCHAR(500)             DEFAULT NULL   COMMENT '详情',
    `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_log_user` (`user_id`),
    KEY `idx_log_time` (`created_at`),
    KEY `idx_log_action` (`action`),
    CONSTRAINT `fk_log_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '操作日志表';


-- ----------------------------------------------------------------------------
-- 7. 住宿费用变更日志表 room_fee_log
--    由触发器 trg_room_after_update_fee 自动写入
-- ----------------------------------------------------------------------------
CREATE TABLE `room_fee_log` (
    `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `room_id`    BIGINT UNSIGNED NOT NULL                COMMENT '寝室 id',
    `old_fee`    DECIMAL(10, 2)   NOT NULL                COMMENT '变更前费用',
    `new_fee`    DECIMAL(10, 2)   NOT NULL                COMMENT '变更后费用',
    `changed_at` DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '变更时间',
    PRIMARY KEY (`id`),
    KEY `idx_fee_room` (`room_id`),
    CONSTRAINT `fk_fee_room` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '寝室住宿费用变更日志表';
