-- 第五期：积分兑换、站内消息、经营数据、工作台（PRD 7.9、7.12、8.4、8.7）。微信订阅消息已于 2026-12-02 移除。
-- 可重复执行：建表使用 if not exists，参数、定时任务、菜单先删后插。

-- 1. 兑换商品（PRD 7.9、8.4）
create table if not exists craft_exchange_goods (
  goods_id bigint not null auto_increment comment '商品ID',
  name varchar(30) not null comment '商品名称',
  image varchar(255) not null default '' comment '商品图片',
  points int not null comment '所需积分',
  stock int not null default 0 comment '库存',
  limit_per_member int not null default 0 comment '每人限兑数量，0 为不限',
  status char(1) not null default '1' comment '状态（0上架 1下架）',
  sort_order int not null default 0 comment '排序',
  del_flag char(1) not null default '0' comment '删除标记',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (goods_id),
  key idx_craft_exchange_goods_status (del_flag, status, sort_order)
) engine=InnoDB comment='积分兑换商品';

-- 2. 兑换单：一单一件，到店出示会员码由店员核销领取，不支持快递
create table if not exists craft_exchange_order (
  order_id bigint not null auto_increment comment '兑换单ID',
  order_no varchar(32) not null comment '兑换单号',
  member_id bigint not null comment '会员ID',
  goods_id bigint not null comment '商品ID',
  goods_name varchar(30) not null comment '商品名称快照',
  goods_image varchar(255) not null default '' comment '商品图片快照',
  points int not null comment '扣除积分',
  status varchar(10) not null comment '状态（PENDING待领取 PICKED已领取 CANCELLED已取消 EXPIRED超时取消）',
  expire_time datetime not null comment '领取截止时间，超时自动取消并退回积分、回补库存',
  remind_sent tinyint(1) not null default 0 comment '到期提醒已发送',
  pick_by varchar(64) default null comment '核销人',
  pick_time datetime default null comment '领取时间',
  cancel_by varchar(64) default null comment '取消人（会员取消为空）',
  cancel_reason varchar(200) default null comment '取消原因',
  cancel_time datetime default null comment '取消时间',
  create_time datetime not null comment '兑换时间',
  primary key (order_id),
  unique key uk_craft_exchange_order_no (order_no),
  key idx_craft_exchange_order_member (member_id, status),
  key idx_craft_exchange_order_goods (goods_id, member_id, status),
  key idx_craft_exchange_order_expire (status, expire_time)
) engine=InnoDB comment='积分兑换单';

-- 3. 站内消息（PRD 7.12）：余额、积分、返利、悬赏、兑换变动
create table if not exists craft_message (
  message_id bigint not null auto_increment comment '消息ID',
  member_id bigint not null comment '会员ID',
  type varchar(10) not null comment '类型（BALANCE余额 POINTS积分 REBATE返利 BOUNTY悬赏 EXCHANGE兑换）',
  title varchar(50) not null comment '标题',
  content varchar(300) not null default '' comment '内容',
  link_url varchar(255) not null default '' comment '跳转页面',
  read_flag tinyint(1) not null default 0 comment '已读',
  create_time datetime not null comment '创建时间',
  primary key (message_id),
  key idx_craft_message_member (member_id, read_flag),
  key idx_craft_message_list (member_id, message_id)
) engine=InnoDB comment='会员站内消息';

-- 4. 业务规则（craft.subscribe.% 是已移除的订阅消息规则，这里一并清掉旧数据）
delete from sys_config where config_key like 'craft.exchange.%' or config_key like 'craft.subscribe.%';
insert into sys_config(config_name,config_key,config_value,config_type,create_by,create_time,remark) values
  ('兑换单自动取消天数','craft.exchange.expireDays','30','N','admin',sysdate(),'兑换后超过该天数未到店领取，自动取消并退回积分、回补库存；修改只对之后的兑换生效'),
  ('兑换到期提醒提前天数','craft.exchange.remindDays','3','N','admin',sysdate(),'领取截止前该天数发送待领取到期提醒，0 为不提醒');

-- 5. 定时任务
delete from sys_job where job_id in (105,106);
insert into sys_job(job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,remark) values
  (105,'兑换单超时取消','DEFAULT','craftTask.expireExchanges()','0 */10 * * * ?','3','1','0','admin',sysdate(),'待领取超过领取截止时间，取消并退回积分、回补库存'),
  (106,'兑换到期提醒','DEFAULT','craftTask.remindExchanges()','0 0 10 * * ?','3','1','0','admin',sysdate(),'领取截止前发送站内消息提醒，每单只提醒一次');

-- 6. 菜单：积分兑换、经营数据
delete from sys_role_menu where menu_id between 2500 and 2629;
delete from sys_menu where menu_id between 2500 and 2629;
insert into sys_menu values(2500,'积分兑换','0','10','exchange',null,'','',1,0,'M','0','0','','shopping','admin',sysdate(),'',null,'兑换商品、兑换订单');
insert into sys_menu values(2501,'兑换商品','2500','1','goods','craft/exchange/goods/index','','ExchangeGoods',1,0,'C','0','0','craft:exchange:list','list','admin',sysdate(),'',null,'');
insert into sys_menu values(2502,'兑换订单','2500','2','order','craft/exchange/order/index','','ExchangeOrder',1,0,'C','0','0','craft:exchange:list','form','admin',sysdate(),'',null,'');
insert into sys_menu values(2510,'商品新增','2501','1','','','','',1,0,'F','0','0','craft:exchange:add','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2511,'商品修改','2501','2','','','','',1,0,'F','0','0','craft:exchange:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2512,'商品删除','2501','3','','','','',1,0,'F','0','0','craft:exchange:remove','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2513,'核销领取','2502','1','','','','',1,0,'F','0','0','craft:exchange:pick','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2514,'取消兑换','2502','2','','','','',1,0,'F','0','0','craft:exchange:cancel','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2600,'经营数据','0','11','stats',null,'','',1,0,'M','0','0','','chart','admin',sysdate(),'',null,'结算渠道、套餐匹配、会员与储值、返利与积分统计');
insert into sys_menu values(2601,'结算渠道统计','2600','1','channel','craft/stats/channel/index','','StatsChannel',1,0,'C','0','0','craft:stats:view','chart','admin',sysdate(),'',null,'');
insert into sys_menu values(2602,'套餐匹配统计','2600','2','package','craft/stats/package/index','','StatsPackage',1,0,'C','0','0','craft:stats:view','chart','admin',sysdate(),'',null,'');
insert into sys_menu values(2603,'会员与储值统计','2600','3','member','craft/stats/member/index','','StatsMember',1,0,'C','0','0','craft:stats:view','chart','admin',sysdate(),'',null,'');
insert into sys_menu values(2604,'返利与积分统计','2600','4','points','craft/stats/points/index','','StatsPoints',1,0,'C','0','0','craft:stats:view','chart','admin',sysdate(),'',null,'含积分、邀请、悬赏统计');

-- 7. 路由名去重：若依用 route_name（为空时取 path 首字母大写）作为 Vue 路由名，同名会互相覆盖导致页面 404。
-- 经营数据的 member / package / points 与会员列表、积分流水、团购套餐重名，公告管理与系统「通知公告」重名，统一指定唯一路由名。
update sys_menu set route_name='CraftMember' where menu_id=2130;
update sys_menu set route_name='CraftPoints' where menu_id=2138;
update sys_menu set route_name='CraftPackage' where menu_id=2140;
update sys_menu set route_name='CraftNotice' where menu_id=2220;
