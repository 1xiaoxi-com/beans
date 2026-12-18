DROP TABLE IF EXISTS craft_stock_ledger;
DROP TABLE IF EXISTS craft_inbound_detail;
DROP TABLE IF EXISTS craft_stock;
DROP TABLE IF EXISTS craft_inbound;

CREATE TABLE craft_inbound (
  inbound_id bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  item_name varchar(200) NOT NULL COMMENT '购买物品',
  store_name varchar(200) NOT NULL COMMENT '店铺名称',
  quantity decimal(18,3) NOT NULL COMMENT '购买数量',
  total_amount decimal(18,2) NOT NULL COMMENT '总金额',
  purchase_time datetime NOT NULL COMMENT '购买时间',
  remark varchar(500) DEFAULT NULL COMMENT '备注',
  create_by varchar(64) DEFAULT '' COMMENT '创建者',
  create_time datetime DEFAULT NULL COMMENT '创建时间',
  update_by varchar(64) DEFAULT '' COMMENT '更新者',
  update_time datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (inbound_id),
  KEY idx_craft_inbound_item (item_name),
  KEY idx_craft_inbound_store (store_name),
  KEY idx_craft_inbound_time (purchase_time)
) ENGINE=InnoDB COMMENT='网购记录';

DELETE FROM sys_role_menu WHERE menu_id IN (2006,2007,2008);
DELETE FROM sys_menu WHERE menu_id IN (2006,2007,2008);
UPDATE sys_menu SET menu_name='购买记录', remark='记录购买物品、店铺、数量和总金额' WHERE menu_id=2001;
