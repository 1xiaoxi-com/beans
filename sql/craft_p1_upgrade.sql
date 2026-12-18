-- =============================================================
-- P1 级业务流程升级脚本（可重复幂等执行）
-- 1. P1-1: 拼豆悬赏双方站内留言板 craft_bounty_comment
-- 2. P1-2: 悬赏超期一键收回宽限小时数配置 craft.bounty.overdueReclaimHours
-- 3. P1-3: 提现状态补充 CANCELLED（会员撤回）注释
-- 4. P1-4: 美甲师表 craft_nail_technician、预约/开台美甲扩展字段、
--          美甲单时段上限配置 craft.booking.nailMaxPerSlot、后台「美甲师管理」菜单
-- =============================================================

-- 1. P1-1: 悬赏双方站内留言板
create table if not exists craft_bounty_comment (
  comment_id bigint not null auto_increment comment '留言ID',
  bounty_id bigint not null comment '悬赏ID',
  member_id bigint not null comment '发送人会员ID',
  role varchar(16) not null comment '身份（PUBLISHER发布人/TAKER接单人）',
  content varchar(500) not null comment '留言内容',
  images varchar(2000) default '' comment '图片URL，逗号分隔（最多3张）',
  create_time datetime not null comment '发送时间',
  primary key (comment_id),
  key idx_bounty_comment_bounty (bounty_id, comment_id)
) engine=InnoDB comment='拼豆悬赏双方站内留言';

-- 2. P1-2: 悬赏制作超期宽限小时数（超过截止时间 N 小时仍未寄存，发布人可一键收回退分）
insert into sys_config(config_name, config_key, config_value, config_type, create_by, create_time, remark)
select '制作超期可收回小时数', 'craft.bounty.overdueReclaimHours', '24', 'N', 'admin', sysdate(),
       '制作中超过截止时间多少小时仍未寄存成品时，允许发布人一键收回解约并退回积分'
from dual
where not exists (select 1 from sys_config where config_key = 'craft.bounty.overdueReclaimHours');

-- 3. P1-3: 提现单状态补充 CANCELLED
alter table craft_withdraw modify column status varchar(16) not null default 'PENDING'
  comment 'PENDING待审核/PAYING打款中/COMPLETED已完成/REJECTED已驳回/CANCELLED会员已撤回';

-- 4. P1-4: 美甲师管理表
create table if not exists craft_nail_technician (
  technician_id bigint not null auto_increment comment '美甲师ID',
  name varchar(30) not null comment '美甲师姓名/艺名',
  avatar varchar(255) default '' comment '头像/展示图',
  title varchar(30) default '' comment '头衔/级别（如高级美甲师）',
  specialty varchar(120) default '' comment '擅长风格/项目',
  phone varchar(20) default '' comment '联系电话（仅门店后台可见）',
  sort_order int not null default 0 comment '排序（越小越靠前）',
  enabled tinyint(1) not null default 1 comment '是否在岗可约（1在岗 0休假停用）',
  del_flag char(1) not null default '0' comment '删除标志（0正常 1已删除）',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime comment '更新时间',
  remark varchar(200) default '' comment '备注',
  primary key (technician_id),
  key idx_nail_tech_enabled (del_flag, enabled, sort_order)
) engine=InnoDB comment='门店美甲师';

-- 5. P1-4: 预约表扩展（美甲师、意向美甲套餐、项目名快照、款式备注）
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'technician_id');
set @sql := if(@exists = 0,
  "alter table craft_table_booking add column technician_id bigint default null comment '预约指定美甲师ID（可空表示到店安排）' after member_id, add key idx_craft_booking_tech (technician_id, start_time, end_time)",
  'select ''craft_table_booking.technician_id already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'package_id');
set @sql := if(@exists = 0,
  "alter table craft_table_booking add column package_id bigint default null comment '意向美甲套餐ID' after technician_id",
  'select ''craft_table_booking.package_id already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'service_name');
set @sql := if(@exists = 0,
  "alter table craft_table_booking add column service_name varchar(80) default null comment '意向服务项目名称' after package_id",
  'select ''craft_table_booking.service_name already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_booking' and column_name = 'remark');
set @sql := if(@exists = 0,
  "alter table craft_table_booking add column remark varchar(200) default null comment '顾客预约备注（美甲款式/颜色偏好等）' after status",
  'select ''craft_table_booking.remark already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 6. P1-4: 开台记录表扩展（服务美甲师）
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_session' and column_name = 'technician_id');
set @sql := if(@exists = 0,
  "alter table craft_table_session add column technician_id bigint default null comment '服务美甲师ID（美甲工位开台）' after member_id",
  'select ''craft_table_session.technician_id already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 7. P1-4: 美甲单时段预约上限配置
insert into sys_config(config_name, config_key, config_value, config_type, create_by, create_time, remark)
select '美甲单时段预约上限', 'craft.booking.nailMaxPerSlot', '2', 'N', 'admin', sysdate(),
       '美甲每个时段最多可接收的预约单数（含待确认、已确认、已核销）'
from dual
where not exists (select 1 from sys_config where config_key = 'craft.booking.nailMaxPerSlot');

-- 8. P1-4: 管理后台菜单「美甲师管理」（挂在 2100 门店运营 下）
insert ignore into sys_menu values
  (2610, '美甲师管理', 2100, 8, 'technician', 'craft/table/technician/index', '', '', 1, 0, 'C', '0', '0', 'craft:technician:list', 'peoples', 'admin', sysdate(), '', null, '门店美甲师维护与排班状态');
insert ignore into sys_menu values
  (2611, '美甲师查询', 2610, 1, '', '', '', '', 1, 0, 'F', '0', '0', 'craft:technician:list', '#', 'admin', sysdate(), '', null, '');
insert ignore into sys_menu values
  (2612, '美甲师维护', 2610, 2, '', '', '', '', 1, 0, 'F', '0', '0', 'craft:technician:edit', '#', 'admin', sysdate(), '', null, '');
