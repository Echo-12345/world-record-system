-- ============================================================
-- 世界纪录录入管理系统 —— 建库 + 建表脚本
-- 使用方法：在 Navicat 中新建查询，粘贴本文件全部内容后点“运行”
-- ============================================================

CREATE DATABASE IF NOT EXISTS world_record_system DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
USE world_record_system;

DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS certification_record;
DROP TABLE IF EXISTS evidence;
DROP TABLE IF EXISTS challenge_application;
DROP TABLE IF EXISTS record;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(50) NOT NULL UNIQUE COMMENT '登录名',
  password VARCHAR(100) NOT NULL COMMENT '密码',
  real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
  email VARCHAR(100) COMMENT '邮箱',
  phone VARCHAR(20) COMMENT '手机号',
  role ENUM('CHALLENGER','ADJUDICATOR','ADMIN') NOT NULL DEFAULT 'CHALLENGER' COMMENT '角色',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) COMMENT='用户表';

CREATE TABLE category (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '分类ID',
  name VARCHAR(50) NOT NULL UNIQUE COMMENT '分类名称',
  description VARCHAR(255) COMMENT '分类描述',
  sort INT NOT NULL DEFAULT 0 COMMENT '排序号'
) COMMENT='纪录分类表';

CREATE TABLE record (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '纪录ID',
  category_id BIGINT UNSIGNED NOT NULL COMMENT '分类ID',
  title VARCHAR(100) NOT NULL COMMENT '纪录名称',
  record_value VARCHAR(50) NOT NULL COMMENT '纪录成绩',
  unit VARCHAR(20) COMMENT '计量单位',
  holder_name VARCHAR(50) COMMENT '保持者姓名/团队',
  achieved_date DATE COMMENT '达成日期',
  status ENUM('PENDING','PUBLISHED','BROKEN') NOT NULL DEFAULT 'PENDING' COMMENT '状态',
  replaced_by_id BIGINT UNSIGNED NULL COMMENT '打破本纪录的新纪录ID',
  publish_time DATETIME COMMENT '发布时间',
  KEY idx_category (category_id),
  KEY idx_status (status),
  CONSTRAINT fk_record_category FOREIGN KEY (category_id) REFERENCES category(id) ON DELETE RESTRICT,
  CONSTRAINT fk_record_replaced FOREIGN KEY (replaced_by_id) REFERENCES record(id) ON DELETE SET NULL
) COMMENT='世界纪录表';

CREATE TABLE challenge_application (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '申请ID',
  applicant_id BIGINT UNSIGNED NOT NULL COMMENT '申请人ID',
  record_id BIGINT UNSIGNED NOT NULL COMMENT '目标纪录ID',
  challenge_value VARCHAR(50) NOT NULL COMMENT '挑战成绩',
  description TEXT COMMENT '挑战描述',
  status ENUM('DRAFT','SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','WITHDRAWN') NOT NULL DEFAULT 'DRAFT' COMMENT '申请状态',
  submit_time DATETIME COMMENT '提交时间',
  review_time DATETIME COMMENT '审核时间',
  reject_reason VARCHAR(255) COMMENT '驳回原因',
  KEY idx_applicant (applicant_id),
  KEY idx_record (record_id),
  KEY idx_status (status),
  CONSTRAINT fk_app_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user(id) ON DELETE CASCADE,
  CONSTRAINT fk_app_record FOREIGN KEY (record_id) REFERENCES record(id) ON DELETE CASCADE
) COMMENT='挑战申请表';

CREATE TABLE evidence (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '证据ID',
  application_id BIGINT UNSIGNED NOT NULL COMMENT '申请ID',
  file_name VARCHAR(255) NOT NULL COMMENT '文件名',
  file_path VARCHAR(500) NOT NULL COMMENT '存储路径',
  file_type VARCHAR(20) COMMENT '文件类型',
  file_size BIGINT UNSIGNED COMMENT '文件大小(字节)',
  sha256 CHAR(64) COMMENT 'SHA-256摘要',
  upload_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  KEY idx_application (application_id),
  CONSTRAINT fk_evidence_app FOREIGN KEY (application_id) REFERENCES challenge_application(id) ON DELETE CASCADE
) COMMENT='证据材料表';

CREATE TABLE certification_record (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '认证记录ID',
  application_id BIGINT UNSIGNED NOT NULL COMMENT '申请ID',
  adjudicator_id BIGINT UNSIGNED NOT NULL COMMENT '审核员ID',
  decision ENUM('APPROVED','REJECTED') NOT NULL COMMENT '裁决结果',
  certified_value VARCHAR(50) COMMENT '认证成绩',
  comment VARCHAR(255) COMMENT '裁决意见',
  certify_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '裁决时间',
  UNIQUE KEY uk_application (application_id),
  KEY idx_adjudicator (adjudicator_id),
  CONSTRAINT fk_cert_app FOREIGN KEY (application_id) REFERENCES challenge_application(id) ON DELETE CASCADE,
  CONSTRAINT fk_cert_user FOREIGN KEY (adjudicator_id) REFERENCES sys_user(id) ON DELETE RESTRICT
) COMMENT='认证记录表';

CREATE TABLE notification (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '通知ID',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '接收用户ID',
  title VARCHAR(100) NOT NULL COMMENT '标题',
  content VARCHAR(500) COMMENT '内容',
  is_read TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  KEY idx_user (user_id),
  CONSTRAINT fk_notify_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) COMMENT='通知表';

CREATE TABLE audit_log (
  id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT COMMENT '日志ID',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '操作用户ID',
  operation VARCHAR(50) NOT NULL COMMENT '操作类型',
  target_type VARCHAR(50) COMMENT '目标类型',
  target_id BIGINT COMMENT '目标ID',
  detail VARCHAR(500) COMMENT '操作详情',
  ip VARCHAR(45) COMMENT '操作IP',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  KEY idx_user (user_id),
  KEY idx_target (target_type, target_id),
  CONSTRAINT fk_log_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE RESTRICT
) COMMENT='审计日志表';
