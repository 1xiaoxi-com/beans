ALTER TABLE craft_inbound
    ADD COLUMN store_type varchar(20) NOT NULL DEFAULT 'CRAFT' COMMENT 'CRAFT手作店、NAIL美甲店' AFTER store_name,
    ADD KEY idx_craft_inbound_store_type (store_type);
