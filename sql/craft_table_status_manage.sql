-- 开台管理完善：台位新增默认「未使用」、台位/区域支持软删除、预约管理与开台记录页面菜单。
-- 可重复执行：列与索引变更前先查 information_schema。

-- 1. craft_table_seat 增加删除标记
set @exists := (select count(1) from information_schema.columns
  where table_schema = database() and table_name = 'craft_table_seat' and column_name = 'del_flag');
set @sql := if(@exists = 0,
  "alter table craft_table_seat add column del_flag char(1) default '0' comment '删除标记（0存在 1删除）'",
  'select ''craft_table_seat.del_flag already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 2. craft_table_area 增加删除标记
set @exists := (select count(1) from information_schema.columns
  where table_schema = database() and table_name = 'craft_table_area' and column_name = 'del_flag');
set @sql := if(@exists = 0,
  "alter table craft_table_area add column del_flag char(1) default '0' comment '删除标记（0存在 1删除）'",
  'select ''craft_table_area.del_flag already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 3. 台位名唯一索引改为应用层校验：软删除后旧名需可复用，唯一索引会把已删除台位的名字永久占住。
set @exists := (select count(1) from information_schema.statistics
  where table_schema = database() and table_name = 'craft_table_seat' and index_name = 'uk_craft_table_seat_name');
set @sql := if(@exists > 0,
  'alter table craft_table_seat drop index uk_craft_table_seat_name',
  'select ''uk_craft_table_seat_name already dropped''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 4. 历史数据：enabled=0 的台位保持「已停用」语义，无需刷数；
--    此后新增且未启用的台位由 insertSeat 落 'UNUSED'。

-- 5. 菜单：预约管理
delete from sys_role_menu where menu_id in (2110,2111,2112,2113,2120);
delete from sys_menu where menu_id in (2110,2111,2112,2113,2120);
insert into sys_menu values(2110,'预约管理','2100','6','booking','craft/table/booking/index','','',1,0,'C','0','0','craft:table:list','date','admin',sysdate(),'',null,'台位预约查询、改期、取消与核销开台');
insert into sys_menu values(2111,'预约查询','2110','1','','','','',1,0,'F','0','0','craft:table:list','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2112,'预约改期','2110','2','','','','',1,0,'F','0','0','craft:table:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2113,'核销开台','2110','3','','','','',1,0,'F','0','0','craft:table:open','#','admin',sysdate(),'',null,'');

-- 6. 菜单：开台记录（只读流水）
insert into sys_menu values(2120,'开台记录','2100','7','session','craft/table/session/index','','',1,0,'C','0','0','craft:table:list','list','admin',sysdate(),'',null,'历史开台记录与计时时长查询');
