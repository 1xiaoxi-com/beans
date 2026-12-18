-- P1：小程序到店预约接后端（PRD 7.10）。
-- 拼豆：选日期、时段、人数，系统按「一台一人」分配可用拼豆台位，每个台位一条预约，同一次预约用 group_no 关联；
-- 美甲：只登记意向时间，不占台位，状态 INTENT 待电话确认 → CONFIRMED 已确认。本期不收定金。
-- 可重复执行。

-- 1. 预约表：会员、业务类型、预约组号；美甲意向不占台位，seat_id 可为空
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'member_id');
set @sql := if(@exists = 0,
  "alter table craft_table_booking add column member_id bigint default null comment '预约会员（小程序预约）' after seat_id, add column biz_type varchar(10) not null default 'BEAD' comment '业务类型（BEAD拼豆 NAIL美甲）' after member_id, add key idx_craft_booking_member (member_id, status)",
  'select ''craft_table_booking.member_id already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'group_no');
set @sql := if(@exists = 0,
  "alter table craft_table_booking add column group_no varchar(32) default null comment '预约组号：小程序一次预约多人时，多个台位共用' after biz_type, add key idx_craft_booking_group (group_no)",
  'select ''craft_table_booking.group_no already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 早期草稿加过 people、remark 两列，PRD 7.10 不需要，存在则删除
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'people');
set @sql := if(@exists = 1, 'alter table craft_table_booking drop column people', 'select 1');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'remark');
set @sql := if(@exists = 1, 'alter table craft_table_booking drop column remark', 'select 1');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

set @nullable := (select is_nullable from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'seat_id');
set @sql := if(@nullable = 'NO',
  "alter table craft_table_booking modify column seat_id bigint default null comment '座位ID（美甲意向预约为空）'",
  'select ''craft_table_booking.seat_id already nullable''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

alter table craft_table_booking modify column status varchar(16) not null comment 'RESERVED待核销/CHECKED_IN已核销/COMPLETED已完成/CANCELLED已取消/EXPIRED已过期；美甲意向 INTENT待确认/CONFIRMED已确认';

-- 2. 业务规则
delete from sys_config where config_key like 'craft.booking.%';
insert into sys_config(config_name,config_key,config_value,config_type,create_by,create_time,remark) values
  ('可预约时段','craft.booking.slots','10:00-12:00,12:00-14:00,14:00-16:00,16:00-18:00,18:00-20:00','N','admin',sysdate(),'逗号分隔，每段格式 HH:mm-HH:mm，拼豆和美甲共用'),
  ('可提前预约天数','craft.booking.days','7','N','admin',sysdate(),'小程序可选今天起的天数'),
  ('每人待到店预约上限','craft.booking.maxActive','2','N','admin',sysdate(),'未到店、未取消的预约达到上限后不能再预约'),
  ('拼豆单次预约最多人数','craft.booking.maxPeople','4','N','admin',sysdate(),'一台一人，人数即分配的台位数');
