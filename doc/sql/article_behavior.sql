-- =============================================================
-- 习悦头条 app 端「文章行为 / 评论」模块建表脚本
-- 适用库：leadnews_article（文章域）
-- 说明：行为数据在 Redis 中做幂等快判，本表做持久化与统计；
--       点赞/收藏/评论数同步回写 ap_article 的 likes / collection / comment 列。
-- =============================================================

USE leadnews_article;

-- -------------------------------------------------------------
-- 1. 文章行为明细表（点赞、不喜欢、收藏、阅读、展现、转发、分享）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ap_article_behavior` (
    `id`            bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       int unsigned    NOT NULL COMMENT '用户id（游客取设备id）',
    `article_id`    bigint unsigned NOT NULL COMMENT '文章id',
    `behavior_type` tinyint unsigned NOT NULL COMMENT '行为类型 1点赞 2不喜欢 3收藏 4阅读 5展现 6转发 7分享',
    `operation`     tinyint unsigned NOT NULL DEFAULT 0 COMMENT '0添加 1取消',
    `count`         int unsigned             DEFAULT 1 COMMENT '累计次数（阅读、展现用）',
    `created_time`  datetime                 DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time`  datetime                 DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_article_type` (`user_id`, `article_id`, `behavior_type`),
    KEY `idx_article_type` (`article_id`, `behavior_type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='app端文章行为明细';

-- -------------------------------------------------------------
-- 2. 用户关注作者关系
--    沿用黑马原版已有的 ap_user_follow(关注) / ap_user_fan(粉丝) 两张表，
--    只补唯一索引避免重复关注；脚本可重复执行。
-- -------------------------------------------------------------
USE leadnews_user;

SET @exists := (SELECT COUNT(*)
                FROM information_schema.statistics
                WHERE table_schema = 'leadnews_user'
                  AND table_name = 'ap_user_follow'
                  AND index_name = 'uk_user_follow');
SET @sql := IF(@exists = 0,
               'ALTER TABLE ap_user_follow ADD UNIQUE KEY uk_user_follow (user_id, follow_id)',
               'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @exists := (SELECT COUNT(*)
                FROM information_schema.statistics
                WHERE table_schema = 'leadnews_user'
                  AND table_name = 'ap_user_fan'
                  AND index_name = 'uk_user_fans');
SET @sql := IF(@exists = 0,
               'ALTER TABLE ap_user_fan ADD UNIQUE KEY uk_user_fans (user_id, fans_id)',
               'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 后续评论相关表回到文章域
USE leadnews_article;

-- -------------------------------------------------------------
-- 3. 文章评论表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ap_comment` (
    `id`           bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `article_id`   bigint unsigned NOT NULL COMMENT '文章id',
    `author_id`    int unsigned             DEFAULT NULL COMMENT '评论人id',
    `author_name`  varchar(50)              DEFAULT NULL COMMENT '评论人昵称',
    `content`      text         NOT NULL COMMENT '评论内容',
    `likes`        int unsigned             DEFAULT 0 COMMENT '点赞数',
    `reply`        int unsigned             DEFAULT 0 COMMENT '回复数',
    `is_display`   tinyint(1)               DEFAULT 1 COMMENT '是否展示 1是 0否',
    `created_time` datetime                 DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` datetime                 DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_article_time` (`article_id`, `created_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文章评论';

-- -------------------------------------------------------------
-- 4. 文章评论回复表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ap_comment_repay` (
    `id`           bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `comment_id`   bigint unsigned NOT NULL COMMENT '所属评论id',
    `parent_id`    bigint unsigned          DEFAULT 0 COMMENT '父回复id（0为一级回复）',
    `author_id`    int unsigned             DEFAULT NULL COMMENT '回复人id',
    `author_name`  varchar(50)              DEFAULT NULL COMMENT '回复人昵称',
    `content`      text         NOT NULL COMMENT '回复内容',
    `likes`        int unsigned             DEFAULT 0 COMMENT '点赞数',
    `is_display`   tinyint(1)               DEFAULT 1 COMMENT '是否展示 1是 0否',
    `created_time` datetime                 DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` datetime                 DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_comment_time` (`comment_id`, `created_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文章评论回复';

-- -------------------------------------------------------------
-- 5. 评论/回复点赞关系表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ap_comment_like` (
    `id`           bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`      int unsigned    NOT NULL COMMENT '用户id',
    `target_id`    bigint unsigned NOT NULL COMMENT '评论或回复id',
    `target_type`  tinyint unsigned NOT NULL COMMENT '0评论 1回复',
    `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_target` (`user_id`, `target_id`, `target_type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='评论点赞关系';
