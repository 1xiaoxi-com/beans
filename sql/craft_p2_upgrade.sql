-- =============================================================
-- P2 级功能升级脚本（可重复幂等执行）
-- 1. P2-2: 门店客服微信/企微二维码配置 craft.store.serviceQr
-- 2. P2-3: 优惠券模板表 craft_coupon、会员领券核销表 craft_member_coupon、后台「优惠券管理」菜单
-- =============================================================

-- 1. P2-2: 门店客服二维码配置
insert into sys_config(config_name, config_key, config_value, config_type, create_by, create_time, remark)
select '门店客服微信二维码', 'craft.store.serviceQr', '', 'N', 'admin', sysdate(),
       '选填；上传后小程序「我的」页展示「添加店长微信」弹窗二维码，留空则仅展示微信在线客服和拨打电话'
from dual
where not exists (select 1 from sys_config where config_key = 'craft.store.serviceQr');

-- 2. P2-3: 优惠券模板表
create table if not exists craft_coupon (
  coupon_id bigint not null auto_increment comment '优惠券模板ID',
  name varchar(60) not null comment '优惠券名称',
  type varchar(16) not null default 'CASH' comment '类型（CASH立减券/DISCOUNT折扣券/EXPERIENCE体验券）',
  biz_type varchar(10) not null default 'ALL' comment '适用业务（ALL通用/BEAD拼豆/NAIL美甲）',
  discount_amount decimal(10,2) not null default 0.00 comment '立减金额（元）',
  discount_rate decimal(4,2) default null comment '折扣（如8.5表示8.5折）',
  min_amount decimal(10,2) not null default 0.00 comment '使用门槛（满多少元可用，0为无门槛）',
  valid_days int not null default 30 comment '领取后有效天数',
  total_stock int not null default 0 comment '发放总量（0表示不限量）',
  claimed_count int not null default 0 comment '已领取数量',
  per_limit int not null default 1 comment '每人限领张数',
  status char(1) not null default '0' comment '状态（0上架可领 1下架停领）',
  del_flag char(1) not null default '0' comment '删除标志（0正常 1已删除）',
  remark varchar(200) default '' comment '使用说明',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime comment '更新时间',
  primary key (coupon_id),
  key idx_craft_coupon_status (del_flag, status)
) engine=InnoDB comment='门店优惠券模板';

-- 3. P2-3: 会员领取与核销记录表
create table if not exists craft_member_coupon (
  member_coupon_id bigint not null auto_increment comment '记录ID',
  coupon_id bigint not null comment '优惠券模板ID',
  member_id bigint not null comment '会员ID',
  coupon_code varchar(32) not null comment '核销券码',
  coupon_name varchar(60) not null comment '优惠券名称快照',
  type varchar(16) not null default 'CASH' comment '类型快照',
  biz_type varchar(10) not null default 'ALL' comment '适用业务快照',
  discount_amount decimal(10,2) not null default 0.00 comment '立减金额快照',
  discount_rate decimal(4,2) default null comment '折扣快照',
  min_amount decimal(10,2) not null default 0.00 comment '使用门槛快照',
  status varchar(16) not null default 'UNUSED' comment '状态（UNUSED未使用/USED已核销/EXPIRED已过期）',
  claim_time datetime not null comment '领取/发放时间',
  expire_time datetime not null comment '到期时间',
  used_time datetime default null comment '核销时间',
  verify_by varchar(64) default '' comment '核销操作人',
  verify_remark varchar(200) default '' comment '核销或发放备注',
  primary key (member_coupon_id),
  unique key uk_member_coupon_code (coupon_code),
  key idx_member_coupon_member (member_id, status),
  key idx_member_coupon_tpl (coupon_id, member_id)
) engine=InnoDB comment='会员优惠券领取与核销记录';

-- 4. P2-3: 管理后台菜单「优惠券管理」（挂在 2300 会员管理 下）
insert ignore into sys_menu values
  (2620, '优惠券管理', 2300, 7, 'coupon', 'craft/coupon/index', '', '', 1, 0, 'C', '0', '0', 'craft:coupon:list', 'discount', 'admin', sysdate(), '', null, '优惠券模板、定向发券与券码核销');
insert ignore into sys_menu values
  (2621, '优惠券查询', 2620, 1, '', '', '', '', 1, 0, 'F', '0', '0', 'craft:coupon:list', '#', 'admin', sysdate(), '', null, '');
insert ignore into sys_menu values
  (2622, '优惠券维护与核销', 2620, 2, '', '', '', '', 1, 0, 'F', '0', '0', 'craft:coupon:edit', '#', 'admin', sysdate(), '', null, '');
