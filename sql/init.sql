-- 高校电子证照管理系统 MySQL 初始化脚本
CREATE DATABASE IF NOT EXISTS ca_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ca_system;

-- 管理员（密码 admin/password 的 BCrypt 哈希，首次启动也会由 DataInitializer 写入）
-- 高校、学生、印章、证照等业务表由 JPA ddl-auto=update 自动创建
-- 生产环境建议 ddl-auto=validate 并手动执行迁移
