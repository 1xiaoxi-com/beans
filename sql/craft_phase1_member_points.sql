-- 第一期：会员号与注册来源、小程序团购套餐、开台关联会员、按时长匹配套餐结算、积分账户与流水、业务规则。
-- 可重复执行：列变更前先查 information_schema，建表使用 if not exists，菜单与参数先删后插。

-- 1. 会员：会员号、注册来源
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_member' and column_name = 'member_no');
set @sql := if(@exists = 0,
  "alter table craft_member add column member_no varchar(16) default null comment '会员号' after member_id, add column register_source varchar(20) not null default 'DIRECT' comment '注册来源（INVITE邀请 STORE_QR门店物料 SHARE分享卡片 DIRECT直接进入）' after phone_bind_time, add column register_scene varchar(64) default null comment '注册时的微信场景值与参数' after register_source, add unique key uk_craft_member_no (member_no)",
  'select ''craft_member.member_no already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;
-- 已注册会员补会员号，规则与注册时一致：D + 7 位会员ID
update craft_member set member_no=concat('D',lpad(member_id,7,'0')) where member_no is null;

-- 2. 台位区域：业务类型。美甲工位所在区域设为 NAIL，结算时手动选择美甲套餐
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_area' and column_name = 'biz_type');
set @sql := if(@exists = 0,
  "alter table craft_table_area add column biz_type varchar(10) not null default 'BEAD' comment '业务类型（BEAD拼豆 NAIL美甲）' after area_name",
  'select ''craft_table_area.biz_type already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 3. 开台记录：关联会员与消费单
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_table_session' and column_name = 'member_id');
set @sql := if(@exists = 0,
  "alter table craft_table_session add column member_id bigint default null comment '关联会员ID' after booking_id, add column settle_id bigint default null comment '消费单ID' after member_id, add key idx_craft_session_member (member_id)",
  'select ''craft_table_session.member_id already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 4. 小程序团购套餐
create table if not exists craft_package (
  package_id bigint not null auto_increment comment '套餐ID',
  package_name varchar(50) not null comment '套餐名称',
  biz_type varchar(10) not null comment '业务类型（BEAD拼豆 NAIL美甲）',
  match_type varchar(10) not null comment '匹配方式（DURATION按时长 MANUAL手动选择）',
  duration_minutes int default null comment '套餐时长（分钟），按时长匹配必填',
  stored_price decimal(10,2) not null comment '储值价',
  platform_price decimal(10,2) default null comment '参考平台价',
  points int not null comment '积分',
  cover varchar(255) default '' comment '封面',
  description varchar(500) default '' comment '说明',
  status char(1) not null default '1' comment '状态（0上架 1下架）',
  sort_order int not null default 0 comment '排序',
  del_flag char(1) not null default '0' comment '删除标记（0存在 1删除）',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (package_id),
  key idx_craft_package_status (status, biz_type, match_type)
) engine=InnoDB comment='小程序团购套餐';

-- 5. 消费单：一次开台结算一张，套餐快照存明细表
create table if not exists craft_settlement (
  settle_id bigint not null auto_increment comment '消费单ID',
  settle_no varchar(32) not null comment '消费单号',
  session_id bigint not null comment '开台记录ID',
  seat_id bigint not null comment '台位ID',
  member_id bigint default null comment '会员ID，散客为空',
  biz_type varchar(10) not null comment '业务类型（BEAD拼豆 NAIL美甲）',
  open_time datetime not null comment '开台时间',
  close_time datetime not null comment '结束时间',
  actual_minutes int not null comment '实际时长（分钟）',
  matched_package_id bigint default null comment '系统匹配套餐ID',
  matched_package_name varchar(50) default null comment '系统匹配套餐名称',
  changed tinyint(1) not null default 0 comment '是否改选套餐',
  change_reason varchar(200) default null comment '改选原因',
  pay_channel varchar(16) not null comment '支付渠道（STORED储值 MEITUAN美团 DOUYIN抖音 ONSITE现场支付）',
  stored_amount decimal(10,2) not null default 0 comment '套餐储值价合计',
  deduct_amount decimal(10,2) not null default 0 comment '余额扣款金额（仅储值渠道）',
  points int not null default 0 comment '发放积分',
  no_score_reason varchar(50) default null comment '未计分原因',
  status varchar(10) not null default 'DONE' comment '状态（DONE已完成 REVOKED已撤销）',
  remark varchar(200) default null comment '备注',
  create_by varchar(64) default '' comment '结算人',
  create_time datetime default null comment '结算时间',
  revoke_by varchar(64) default null comment '撤销人',
  revoke_time datetime default null comment '撤销时间',
  revoke_reason varchar(200) default null comment '撤销原因',
  primary key (settle_id),
  unique key uk_craft_settlement_no (settle_no),
  unique key uk_craft_settlement_session (session_id),
  key idx_craft_settlement_member (member_id, create_time),
  key idx_craft_settlement_time (create_time)
) engine=InnoDB comment='消费单';

create table if not exists craft_settlement_item (
  item_id bigint not null auto_increment comment '明细ID',
  settle_id bigint not null comment '消费单ID',
  package_id bigint not null comment '套餐ID',
  package_name varchar(50) not null comment '套餐名称快照',
  biz_type varchar(10) not null comment '业务类型快照',
  match_type varchar(10) not null comment '匹配方式快照',
  duration_minutes int default null comment '套餐时长快照',
  stored_price decimal(10,2) not null comment '储值价快照',
  points int not null comment '积分快照',
  primary key (item_id),
  key idx_craft_settlement_item_settle (settle_id)
) engine=InnoDB comment='消费单套餐明细';

-- 6. 积分账户与流水
create table if not exists craft_points_account (
  member_id bigint not null comment '会员ID',
  available int not null default 0 comment '可用积分（撤销冲回时允许为负）',
  frozen int not null default 0 comment '冻结积分',
  total_earned int not null default 0 comment '累计获得',
  version int not null default 0 comment '版本号',
  create_time datetime default null comment '创建时间',
  update_time datetime default null comment '更新时间',
  primary key (member_id)
) engine=InnoDB comment='积分账户';

create table if not exists craft_points_log (
  log_id bigint not null auto_increment comment '流水ID',
  member_id bigint not null comment '会员ID',
  biz_type varchar(20) not null comment '业务类型（SETTLE开台结算 SETTLE_REVOKE撤销结算 ADJUST后台调整）',
  biz_no varchar(32) not null comment '业务单号',
  change_available int not null default 0 comment '可用积分变动',
  change_frozen int not null default 0 comment '冻结积分变动',
  available_after int not null comment '变动后可用积分',
  frozen_after int not null comment '变动后冻结积分',
  title varchar(50) not null comment '展示标题',
  operator varchar(64) default '' comment '操作人',
  remark varchar(200) default null comment '备注',
  create_time datetime default null comment '时间',
  primary key (log_id),
  unique key uk_craft_points_log_biz (biz_type, biz_no, member_id),
  key idx_craft_points_log_member (member_id, log_id)
) engine=InnoDB comment='积分流水';

-- 7. 业务规则（若依参数表，config_type=N 表示非内置）
delete from sys_config where config_key in ('craft.settle.minMinutes','craft.settle.graceMinutes','craft.store.name','craft.store.address','craft.store.phone','craft.store.hours','craft.store.latitude','craft.store.longitude');
insert into sys_config(config_name,config_key,config_value,config_type,create_by,create_time,remark) values
  ('最短计分时长（分钟）','craft.settle.minMinutes','15','N','admin',sysdate(),'开台时长低于该值视为误开台，不匹配套餐、不发积分'),
  ('套餐匹配宽限时长（分钟）','craft.settle.graceMinutes','10','N','admin',sysdate(),'实际时长不超过套餐时长加宽限时长时匹配该套餐'),
  ('门店名称','craft.store.name','燃尽了豆','N','admin',sysdate(),'小程序首页展示'),
  ('门店地址','craft.store.address','山东省潍坊市寿光市巨能城天玺苑s3号楼沿街商业s08号商铺','N','admin',sysdate(),'小程序首页展示'),
  ('门店电话','craft.store.phone','15863663628','N','admin',sysdate(),'小程序首页展示'),
  ('营业时间','craft.store.hours','周一至周日 10:00 - 20:00','N','admin',sysdate(),'小程序首页展示'),
  ('门店纬度','craft.store.latitude','36.87886','N','admin',sysdate(),'小程序导航'),
  ('门店经度','craft.store.longitude','118.76927','N','admin',sysdate(),'小程序导航');

-- 8. 菜单
delete from sys_role_menu where menu_id in (2133,2134,2140,2141,2142,2143,2144,2150,2151,2152,2160,2161,2162);
delete from sys_menu where menu_id in (2133,2134,2140,2141,2142,2143,2144,2150,2151,2152,2160,2161,2162);
update sys_menu set menu_name='会员管理', remark='会员查询、停用、积分明细' where menu_id=2130;
update sys_menu set menu_name='会员查询' where menu_id=2131;
update sys_menu set menu_name='会员停用' where menu_id=2132;
insert into sys_menu values(2133,'识别会员','2130','3','','','','',1,0,'F','0','0','craft:member:lookup','#','admin',sysdate(),'',null,'扫会员码、按会员号或手机号识别会员');
insert into sys_menu values(2134,'积分明细','2130','4','','','','',1,0,'F','0','0','craft:member:points','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2140,'团购套餐','2100','2','package','craft/package/index','','',1,0,'C','0','0','craft:package:list','shopping','admin',sysdate(),'',null,'小程序团购套餐');
insert into sys_menu values(2141,'套餐查询','2140','1','','','','',1,0,'F','0','0','craft:package:list','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2142,'套餐新增','2140','2','','','','',1,0,'F','0','0','craft:package:add','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2143,'套餐修改','2140','3','','','','',1,0,'F','0','0','craft:package:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2144,'套餐删除','2140','4','','','','',1,0,'F','0','0','craft:package:remove','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2150,'消费单','2100','3','settle','craft/settle/index','','',1,0,'C','0','0','craft:settle:list','documentation','admin',sysdate(),'',null,'开台结算生成的消费单');
insert into sys_menu values(2151,'消费单查询','2150','1','','','','',1,0,'F','0','0','craft:settle:list','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2152,'撤销结算','2150','2','','','','',1,0,'F','0','0','craft:settle:revoke','#','admin',sysdate(),'',null,'店长权限，24 小时内可撤销');
insert into sys_menu values(2160,'业务规则','1','10','rule','craft/rule/index','','',1,0,'C','0','0','craft:rule:list','tool','admin',sysdate(),'',null,'门店信息、套餐匹配规则');
insert into sys_menu values(2161,'规则查询','2160','1','','','','',1,0,'F','0','0','craft:rule:list','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2162,'规则修改','2160','2','','','','',1,0,'F','0','0','craft:rule:edit','#','admin',sysdate(),'',null,'');
