-- 在 MySQL 中执行本文件后，启动程序会由 JPA 自动创建九张业务表。
-- users、section、post、post_image、comment、post_like、favorite、report、moderation_record。
CREATE DATABASE IF NOT EXISTS sports_forum
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

-- 默认配置账号为 root，密码为空。请在 application.yml 或环境变量中改成你的真实账号。
-- 环境变量示例：DB_USERNAME=root，DB_PASSWORD=你的密码。
