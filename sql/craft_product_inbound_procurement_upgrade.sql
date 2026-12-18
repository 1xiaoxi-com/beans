ALTER TABLE craft_inbound
    ADD COLUMN purchase_platform varchar(64) NULL COMMENT '采购平台' AFTER supplier,
    ADD COLUMN platform_order_no varchar(100) NULL COMMENT '平台订单号' AFTER purchase_platform,
    ADD COLUMN goods_amount decimal(18,2) NOT NULL DEFAULT 0 COMMENT '货品金额' AFTER inbound_time,
    ADD COLUMN freight_amount decimal(18,2) NOT NULL DEFAULT 0 COMMENT '运费' AFTER goods_amount,
    ADD COLUMN discount_amount decimal(18,2) NOT NULL DEFAULT 0 COMMENT '优惠金额' AFTER freight_amount,
    ADD COLUMN paid_amount decimal(18,2) NOT NULL DEFAULT 0 COMMENT '应付实付金额' AFTER discount_amount,
    ADD COLUMN payment_status varchar(20) NOT NULL DEFAULT 'UNPAID' COMMENT '付款状态' AFTER paid_amount,
    ADD COLUMN payment_method varchar(32) NULL COMMENT '付款方式' AFTER payment_status,
    ADD COLUMN payment_time datetime NULL COMMENT '付款时间' AFTER payment_method;

ALTER TABLE craft_inbound_detail
    ADD COLUMN unit_price decimal(18,2) NOT NULL DEFAULT 0 COMMENT '采购单价' AFTER quantity,
    ADD COLUMN line_amount decimal(18,2) NOT NULL DEFAULT 0 COMMENT '明细金额' AFTER unit_price;
