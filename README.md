# 世界纪录录入管理系统（Spring Boot 4 + MyBatis-Plus + MySQL + Spring Security + 网页前端）

对应《系统分析与设计》作业“世界纪录录入管理”选题，已实现全部 14 个核心用例，并附带一个由 Spring Boot 直接托管的网页前端（无需 npm）。

## 技术栈
- JDK 17+、Spring Boot 4.2.1、Spring Web、Spring Security + JWT（jjwt）
- MyBatis-Plus 3.5.19、MySQL 8、Lombok
- 前端：原生 HTML + CSS + JavaScript（位于 src/main/resources/static/）

## 一、建库建表
1. Navicat 新建查询，运行 src/main/resources/sql/schema.sql（自动建库 world_record_system + 8 张表）；
2. 再运行 src/main/resources/sql/seed.sql 插入测试数据（3 个账号，密码都是 123456）。

## 二、配置
编辑 src/main/resources/application.properties：
- spring.datasource.username / spring.datasource.password 改成你的 MySQL 账号密码。

## 三、运行
- IDEA 打开本文件夹，运行 com.example.javaproject.JavaprojectApplication；
- 或命令行：mvnw.cmd spring-boot:run；
- 然后浏览器访问 http://localhost:8080/ 即可看到前端页面。

## 四、测试账号（来自 seed.sql）
| 账号 | 密码 | 角色 |
|---|---|---|
| zhangsan | 123456 | 挑战者 CHALLENGER |
| li_adj | 123456 | 审核员 ADJUDICATOR |
| admin | 123456 | 管理员 ADMIN |

## 五、功能清单
- 公共：纪录大厅（搜索/分类）、纪录详情、排行榜
- 挑战者：发起挑战（含证据上传）、我的申请、撤销申请、我的通知
- 审核员：待审核列表、受理、认证裁决（通过自动发布新纪录 / 驳回）
- 管理员：数据概览、分类管理、用户与权限管理、新增纪录、我的通知
- 安全：JWT 登录鉴权、BCrypt 密码、RBAC 角色控制、证据 SHA-256 防篡改校验

## 六、后端接口速览
| 方法 | 路径 | 权限 |
|---|---|---|
| POST | /api/auth/register | 公开 |
| POST | /api/auth/login | 公开 |
| GET | /api/records?keyword=&categoryId= | 公开 |
| GET | /api/records/ranking | 公开 |
| GET | /api/records/{id} | 公开 |
| GET | /api/categories | 公开 |
| POST | /api/evidence/upload | 登录 |
| POST | /api/applications | CHALLENGER |
| GET | /api/applications/my | CHALLENGER |
| PUT | /api/applications/{id}/withdraw | CHALLENGER |
| GET | /api/applications/pending | ADJUDICATOR |
| PUT | /api/applications/{id}/review | ADJUDICATOR |
| POST | /api/applications/{id}/certification | ADJUDICATOR |
| GET | /api/applications/{id} | 登录 |
| GET | /api/notifications/my | 登录 |
| PUT | /api/notifications/{id}/read | 登录 |
| POST/PUT | /api/records | ADMIN |
| POST/PUT/DELETE | /api/categories | ADMIN |
| GET/PUT | /api/users/** | ADMIN |
| GET | /api/admin/stats | ADMIN |
