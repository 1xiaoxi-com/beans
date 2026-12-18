-- ============================================================================
-- P0 业务流程升级 + 微信订阅消息恢复 — 增量数据库脚本（幂等可重复执行）
-- 包含：
--   1. craft_settlement 增加 cash_amount 字段（支持储值+现场补差价混合支付）
--   2. sys_config 补充 8 个微信订阅消息场景配置项（默认留空不发送，后台填入模板JSON即生效）
-- ============================================================================

-- 1. 消费单新增现场补差价列（幂等判断）
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'craft_settlement'
      AND COLUMN_NAME = 'cash_amount'
);
SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE craft_settlement ADD COLUMN cash_amount decimal(10,2) NOT NULL DEFAULT 0 COMMENT ''现场补差价金额（混合支付）'' AFTER deduct_amount',
    'SELECT ''craft_settlement.cash_amount already exists'' AS info'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 微信订阅消息业务规则配置项（8 大场景，默认留空不触发弹窗/推送）
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '开台结算通知', 'craft.subscribe.SETTLE', '', 'N', 'admin', SYSDATE(),
       '可用变量：package 套餐、amount 扣款金额、points 获得积分、channel 支付渠道、time 结算时间'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.SETTLE');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '充值到账通知', 'craft.subscribe.RECHARGE', '', 'N', 'admin', SYSDATE(),
       '可用变量：amount 充值金额、gift 赠送金额、points 赠送积分、time 到账时间'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.RECHARGE');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '提现审核结果通知', 'craft.subscribe.WITHDRAW', '', 'N', 'admin', SYSDATE(),
       '可用变量：amount 提现金额、status 审核结果（审核通过/已驳回）、time 审核时间、tip 备注或驳回原因'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.WITHDRAW');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '悬赏被接单通知', 'craft.subscribe.BOUNTY_TAKEN', '', 'N', 'admin', SYSDATE(),
       '发给发布人。可用变量：title 悬赏标题、taker 接单人昵称、time 接单时间'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.BOUNTY_TAKEN');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '悬赏待验收通知', 'craft.subscribe.BOUNTY_ACCEPTING', '', 'N', 'admin', SYSDATE(),
       '发给发布人。可用变量：title 悬赏标题、time 寄存时间、tip 提示'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.BOUNTY_ACCEPTING');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '悬赏已完成通知', 'craft.subscribe.BOUNTY_DONE', '', 'N', 'admin', SYSDATE(),
       '发给双方。可用变量：title 悬赏标题、points 积分、time 完成时间、result 结果'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.BOUNTY_DONE');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '悬赏超期提醒', 'craft.subscribe.BOUNTY_OVERDUE', '', 'N', 'admin', SYSDATE(),
       '发给双方。可用变量：title 悬赏标题、deadline 截止时间、tip 提示'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.BOUNTY_OVERDUE');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '兑换待领取到期提醒', 'craft.subscribe.EXCHANGE_EXPIRE', '', 'N', 'admin', SYSDATE(),
       '可用变量：goods 商品名称、points 积分、expire 领取截止时间、tip 提示'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'craft.subscribe.EXCHANGE_EXPIRE');
