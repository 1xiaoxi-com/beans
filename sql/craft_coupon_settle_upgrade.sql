-- ============================================================================
-- 优惠券接入开台结算自动抵扣 — 增量数据库脚本（幂等可重复执行）
-- 包含：
--   craft_settlement 新增 member_coupon_id、coupon_name、coupon_discount 三列及索引
-- ============================================================================

SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'craft_settlement'
      AND COLUMN_NAME = 'member_coupon_id'
);
SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE craft_settlement ADD COLUMN member_coupon_id bigint DEFAULT NULL COMMENT ''核销的会员优惠券ID'' AFTER stored_amount, ADD KEY idx_settlement_coupon (member_coupon_id)',
    'SELECT ''craft_settlement.member_coupon_id already exists'' AS info'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'craft_settlement'
      AND COLUMN_NAME = 'coupon_name'
);
SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE craft_settlement ADD COLUMN coupon_name varchar(60) DEFAULT NULL COMMENT ''核销的优惠券名称快照'' AFTER member_coupon_id',
    'SELECT ''craft_settlement.coupon_name already exists'' AS info'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'craft_settlement'
      AND COLUMN_NAME = 'coupon_discount'
);
SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE craft_settlement ADD COLUMN coupon_discount decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT ''优惠券抵扣金额'' AFTER coupon_name',
    'SELECT ''craft_settlement.coupon_discount already exists'' AS info'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
