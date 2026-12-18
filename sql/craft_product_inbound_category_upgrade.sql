ALTER TABLE craft_inbound_detail
    ADD COLUMN category varchar(20) NOT NULL DEFAULT 'CRAFT' COMMENT '采购分类：NAIL美甲、CRAFT手作' AFTER product_name;
