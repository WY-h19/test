-- =============================================================
-- 注册与登录功能 —— 数据库初始化脚本
--
-- 用法（二选一）：
--   1) 命令行：mysql -uroot -p < sql/auth.sql
--   2) Navicat / DataGrip：打开本文件，全选执行
--
-- 说明：本示例只用两张表，独立数据库 takeout_auth。
-- =============================================================

DROP DATABASE IF EXISTS takeout_auth;
CREATE DATABASE takeout_auth DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;
USE takeout_auth;

-- -------------------------------------------------------------
-- 1. 管理端员工账号
-- -------------------------------------------------------------
CREATE TABLE employee (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(32)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT '登录密码（BCrypt 哈希，不是明文）',
    name        VARCHAR(32)  NOT NULL COMMENT '姓名',
    phone       VARCHAR(20)           DEFAULT NULL COMMENT '手机号',
    role        VARCHAR(20)  NOT NULL DEFAULT 'EMPLOYEE' COMMENT '角色：ADMIN 超级管理员 / EMPLOYEE 普通员工',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 禁用',
    create_time DATETIME              DEFAULT NULL,
    update_time DATETIME              DEFAULT NULL,
    PRIMARY KEY (id),
    -- ★ 唯一索引：并发注册同名账号时，第二条 insert 会被数据库直接拒绝
    UNIQUE KEY uk_employee_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '管理端员工账号';

-- -------------------------------------------------------------
-- 2. 用户端用户
-- -------------------------------------------------------------
CREATE TABLE `user` (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    phone       VARCHAR(20)  NOT NULL COMMENT '手机号',
    name        VARCHAR(32)           DEFAULT NULL COMMENT '昵称',
    avatar      VARCHAR(255)          DEFAULT NULL COMMENT '头像',
    create_time DATETIME              DEFAULT NULL,
    PRIMARY KEY (id),
    -- ★ 唯一索引：同一个手机号只能注册一次
    UNIQUE KEY uk_user_phone (phone)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT '用户表';

-- -------------------------------------------------------------
-- 3. 演示数据
-- -------------------------------------------------------------
-- 三个管理端账号，演示密码都是 Abcdef1!（满足强度规则：≥8 位 + 大写 + 小写 + 特殊字符）
-- 下面这串是 Abcdef1! 经过 BCrypt 计算后的哈希值：
--   $2a$ 算法版本  $10$ 强度（2 的 10 次方轮）  $ 随机盐 + 密文
INSERT INTO employee (username, password, name, phone, role, status, create_time, update_time)
VALUES ('admin',   '$2a$10$obsuy9PDO20PVv1cOzaH..zmeD5jsVXXMiQg8E458CuX0hc2uVb6u', '超级管理员', '13800000000', 'ADMIN',    1, NOW(), NOW()),
       ('manager', '$2a$10$obsuy9PDO20PVv1cOzaH..zmeD5jsVXXMiQg8E458CuX0hc2uVb6u', '门店店长',   '13800000001', 'EMPLOYEE', 1, NOW(), NOW());

-- 一个被停用的账号，用来测试「密码对了但账号被禁用」这条分支
INSERT INTO employee (username, password, name, phone, role, status, create_time, update_time)
VALUES ('disabled', '$2a$10$obsuy9PDO20PVv1cOzaH..zmeD5jsVXXMiQg8E458CuX0hc2uVb6u', '已停用账号', '13800000009', 'EMPLOYEE', 0, NOW(), NOW());

-- 用户端不预置数据：用手机号 + 验证码登录，第一次是注册，第二次是登录

-- -------------------------------------------------------------
-- 4. 验证：执行完可以跑这两条看看
-- -------------------------------------------------------------
-- SELECT username, role, status FROM employee;
-- SELECT * FROM `user`;
