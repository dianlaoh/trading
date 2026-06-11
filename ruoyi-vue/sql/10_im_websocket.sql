-- =====================================================
-- 校园二手闲置交易平台 - 实时聊天升级（WebSocket + RabbitMQ）增量脚本
-- 文件用途：为 tr_trade_message 增加「客户端幂等键 client_msg_id」与「送达状态 deliver_status」。
--          · client_msg_id：客户端生成的全局唯一 ID，消费端据唯一索引去重，保证「不重」。
--          · deliver_status：0未送达 / 1已送达，收件人应用层 ACK 后置 1，离线补推依据。
-- 幂等：列 / 索引已存在则跳过；可重复执行。
-- 设计说明见 docs/功能列表与逻辑流程.md「实时聊天」一节。
-- =====================================================

SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS `tr_add_message_im_columns`;
DELIMITER $$
CREATE PROCEDURE `tr_add_message_im_columns`()
BEGIN
    DECLARE v_db VARCHAR(64);
    SET v_db = DATABASE();

    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'tr_trade_message' AND COLUMN_NAME = 'client_msg_id') THEN
        ALTER TABLE `tr_trade_message`
            ADD COLUMN `client_msg_id` VARCHAR(64) DEFAULT NULL
            COMMENT '客户端消息幂等键（UUID），用于去重；REST 发送可为 NULL' AFTER `content`;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'tr_trade_message' AND COLUMN_NAME = 'deliver_status') THEN
        ALTER TABLE `tr_trade_message`
            ADD COLUMN `deliver_status` CHAR(1) DEFAULT '0'
            COMMENT '送达状态：0未送达，1已送达（收件人应用层 ACK 后置 1）' AFTER `read_status`;
    END IF;

    -- client_msg_id 唯一索引：MySQL 允许多个 NULL 并存，故 REST（NULL）不受唯一约束影响
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = v_db AND TABLE_NAME = 'tr_trade_message' AND INDEX_NAME = 'uk_client_msg') THEN
        ALTER TABLE `tr_trade_message`
            ADD UNIQUE INDEX `uk_client_msg` (`client_msg_id`);
    END IF;
END$$
DELIMITER ;

CALL `tr_add_message_im_columns`();
DROP PROCEDURE IF EXISTS `tr_add_message_im_columns`;
