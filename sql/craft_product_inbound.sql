CREATE TABLE craft_inbound (
  inbound_id bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  item_name varchar(200) NOT NULL COMMENT '购买物品',
  store_name varchar(200) NOT NULL COMMENT '店铺名称',
  store_type varchar(20) NOT NULL COMMENT 'CRAFT手作店、NAIL美甲店',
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
  KEY idx_craft_inbound_store_type (store_type),
  KEY idx_craft_inbound_time (purchase_time)
) ENGINE=InnoDB COMMENT='网购记录';

INSERT IGNORE INTO sys_menu VALUES(2100,'门店运营','0','6','store',NULL,'','',1,0,'M','0','0','','shop','admin',sysdate(),'',NULL,'门店运营目录');
INSERT INTO sys_menu VALUES(2001,'购买记录','2100','2','inbound','craft/product/inbound/index','','',1,0,'C','0','0','craft:product:inbound:list','component','admin',sysdate(),'',NULL,'记录购买物品、店铺、数量和总金额');
INSERT INTO sys_menu VALUES(2002,'记录查询','2001','1','','','','',1,0,'F','0','0','craft:product:inbound:query','#','admin',sysdate(),'',NULL,'');
INSERT INTO sys_menu VALUES(2003,'记录新增','2001','2','','','','',1,0,'F','0','0','craft:product:inbound:add','#','admin',sysdate(),'',NULL,'');
INSERT INTO sys_menu VALUES(2004,'记录修改','2001','3','','','','',1,0,'F','0','0','craft:product:inbound:edit','#','admin',sysdate(),'',NULL,'');
INSERT INTO sys_menu VALUES(2005,'记录删除','2001','4','','','','',1,0,'F','0','0','craft:product:inbound:remove','#','admin',sysdate(),'',NULL,'');
INSERT INTO sys_menu VALUES(2009,'记录导出','2001','5','','','','',1,0,'F','0','0','craft:product:inbound:export','#','admin',sysdate(),'',NULL,'');
