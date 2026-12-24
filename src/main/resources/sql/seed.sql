-- ============================================================
-- 世界纪录录入管理系统 —— 演示数据（可选）
-- 密码均为 123456（已用 BCrypt 加密存储）
-- ============================================================
USE world_record_system;

INSERT INTO category (name, description, sort) VALUES
('体育竞技', '体育类世界纪录', 1),
('趣味挑战', '趣味类世界纪录', 2);

INSERT INTO sys_user (username, password, real_name, email, phone, role, status) VALUES
('zhangsan', '$2b$10$08xloItz/z48TJy38J1hneRNTO1vp5omOhe2WE4hwEzC/.2uPSazK', '张三', 'zhangsan@example.com', '13800000001', 'CHALLENGER', 1),
('li_adj', '$2b$10$08xloItz/z48TJy38J1hneRNTO1vp5omOhe2WE4hwEzC/.2uPSazK', '李审核', 'li@example.com', '13800000002', 'ADJUDICATOR', 1),
('admin', '$2b$10$08xloItz/z48TJy38J1hneRNTO1vp5omOhe2WE4hwEzC/.2uPSazK', '管理员', 'admin@example.com', '13800000003', 'ADMIN', 1);

INSERT INTO record (category_id, title, record_value, unit, holder_name, achieved_date, status, publish_time) VALUES
(1, '平板支撑最长时间', '3分28秒', NULL, '王五', '2025-01-01', 'PUBLISHED', '2025-01-02 10:00:00');
