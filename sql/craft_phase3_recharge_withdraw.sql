-- 第三期（不依赖微信支付的部分）：充值套餐、充值订单表、协议、本金提现申请与审核。
-- 可重复执行：建表使用 if not exists，菜单与参数先删后插，协议只在不存在时插入默认正文。

-- 1. 充值套餐（PRD 7.5.1）
create table if not exists craft_recharge_package (
  package_id bigint not null auto_increment comment '套餐ID',
  amount decimal(10,2) not null comment '充值金额（实付，计入本金）',
  gift_amount decimal(10,2) not null default 0 comment '赠送金额',
  gift_points int not null default 0 comment '赠送积分',
  badge varchar(20) default '' comment '角标',
  sort_order int not null default 0 comment '排序',
  status char(1) not null default '1' comment '状态（0上架 1下架）',
  start_time datetime default null comment '活动开始时间，空为不限',
  end_time datetime default null comment '活动结束时间，空为不限',
  del_flag char(1) not null default '0' comment '删除标记',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (package_id)
) engine=InnoDB comment='充值套餐';

-- 2. 充值订单：微信支付接入后由支付回调写入；提现按订单分摊退款、扣回赠送积分
create table if not exists craft_recharge_order (
  order_id bigint not null auto_increment comment '订单ID',
  order_no varchar(32) not null comment '订单号',
  member_id bigint not null comment '会员ID',
  package_id bigint default null comment '充值套餐ID',
  amount decimal(10,2) not null comment '实付金额',
  gift_amount decimal(10,2) not null default 0 comment '赠送金额快照',
  gift_points int not null default 0 comment '赠送积分快照',
  status varchar(10) not null comment '状态（PENDING待支付 PAID已支付 CLOSED已关闭）',
  transaction_id varchar(64) default null comment '微信支付单号',
  pay_time datetime default null comment '支付时间',
  refunded_amount decimal(10,2) not null default 0 comment '已退款金额（提现分摊）',
  clawed_points int not null default 0 comment '已扣回赠送积分',
  create_time datetime default null comment '创建时间',
  update_time datetime default null comment '更新时间',
  primary key (order_id),
  unique key uk_craft_recharge_order_no (order_no),
  key idx_craft_recharge_member (member_id, pay_time)
) engine=InnoDB comment='充值订单';

-- 3. 提现申请与退款明细（PRD 7.5.2）
create table if not exists craft_withdraw (
  withdraw_id bigint not null auto_increment comment '提现ID',
  withdraw_no varchar(32) not null comment '提现单号',
  member_id bigint not null comment '会员ID',
  principal decimal(10,2) not null comment '本金余额（审核时）',
  gift_used decimal(10,2) not null default 0 comment '扣回已使用赠送金',
  rebate_debt decimal(10,2) not null default 0 comment '抵扣返利金欠额',
  gift_forfeit decimal(10,2) not null default 0 comment '清零的剩余赠送金',
  amount decimal(10,2) not null comment '实际提现金额',
  clawed_points int not null default 0 comment '扣回充值赠送积分',
  status varchar(12) not null comment '状态（PENDING待审核 REJECTED已驳回 PAYING打款中 COMPLETED已完成）',
  apply_time datetime not null comment '申请时间',
  review_by varchar(64) default null comment '审核人',
  review_time datetime default null comment '审核时间',
  reject_reason varchar(200) default null comment '驳回原因',
  complete_time datetime default null comment '完成时间',
  primary key (withdraw_id),
  unique key uk_craft_withdraw_no (withdraw_no),
  key idx_craft_withdraw_member (member_id, withdraw_id),
  key idx_craft_withdraw_status (status)
) engine=InnoDB comment='提现申请';

create table if not exists craft_withdraw_item (
  item_id bigint not null auto_increment comment '明细ID',
  withdraw_id bigint not null comment '提现ID',
  order_id bigint default null comment '关联充值订单，空表示没有订单的本金（后台录入）',
  order_no varchar(32) default null comment '充值订单号',
  amount decimal(10,2) not null comment '分摊金额',
  clawed_points int not null default 0 comment '扣回赠送积分',
  method varchar(10) not null comment '退款方式（WECHAT原路退回 OFFLINE线下转账）',
  status varchar(10) not null comment '状态（PENDING待处理 SUCCESS已到账 FAILED失败）',
  refund_no varchar(64) default null comment '微信退款单号',
  transfer_method varchar(30) default null comment '线下转账方式',
  voucher varchar(255) default null comment '到账凭证（图片或说明）',
  handle_by varchar(64) default null comment '处理人',
  handle_time datetime default null comment '处理时间',
  primary key (item_id),
  key idx_craft_withdraw_item_withdraw (withdraw_id)
) engine=InnoDB comment='提现退款明细';

-- 4. 协议正文（PRD 7.11、8.8）
create table if not exists craft_agreement (
  code varchar(20) not null comment '协议编码（USER用户协议 PRIVACY隐私政策 STORED储值协议 BOUNTY悬赏规则）',
  title varchar(50) not null comment '标题',
  content text not null comment '正文',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (code)
) engine=InnoDB comment='协议';

insert ignore into craft_agreement(code,title,content,update_by,update_time) values
('USER','用户协议','（请门店填写用户协议正文）','admin',now()),
('PRIVACY','隐私政策','（请门店填写隐私政策正文。上线前还需在微信公众平台完成隐私协议配置。）','admin',now()),
('STORED','储值协议','一、储值说明\n1. 储值余额由本金、赠送金、返利金三部分组成。本金为您实际支付的充值金额；赠送金为充值套餐赠送的金额；返利金为邀请好友获得的返利。\n2. 余额只能在本店消费，不能转让给他人，不设有效期。\n3. 消费时先扣赠送金，再扣返利金，最后扣本金。\n\n二、提现规则\n1. 只有本金可以申请提现，赠送金和返利金不能提现。\n2. 每次申请提取当前全部可提现金额，不支持部分提现。\n3. 可提现金额 = 本金余额 − 已使用的赠送金 − 返利金欠额，结果小于 0 时不能提现。\n4. 提现完成后，剩余赠送金清零，返利金欠额清零；按提现金额比例扣回充值时赠送的积分，积分不足时扣为负数。\n5. 提现申请由门店审核，审核期间暂停使用余额。审核通过后原路退回或线下转账。\n\n三、门店停业\n（请门店填写停业时的余额处理方式）','admin',now()),
('BOUNTY','悬赏规则','（请门店填写悬赏规则正文，第四期悬赏功能上线时使用）','admin',now());

-- 5. 业务规则：原路退款可追溯的订单时限（PRD 8.8）
delete from sys_config where config_key in ('craft.withdraw.refundDays');
insert into sys_config(config_name,config_key,config_value,config_type,create_by,create_time,remark) values
  ('原路退款订单时限（天）','craft.withdraw.refundDays','365','N','admin',sysdate(),'提现时只对该天数内支付的充值订单原路退款，更早的部分线下转账');

-- 6. 菜单（会员管理目录下）
delete from sys_role_menu where menu_id in (2310,2311,2312,2313,2320,2330,2331,2332,2340,2341);
delete from sys_menu where menu_id in (2310,2311,2312,2313,2320,2330,2331,2332,2340,2341);
insert into sys_menu values(2310,'充值套餐','2300','4','recharge-package','craft/recharge/package/index','','',1,0,'C','0','0','craft:recharge:list','shopping','admin',sysdate(),'',null,'');
insert into sys_menu values(2311,'套餐新增','2310','1','','','','',1,0,'F','0','0','craft:recharge:add','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2312,'套餐修改','2310','2','','','','',1,0,'F','0','0','craft:recharge:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2313,'套餐删除','2310','3','','','','',1,0,'F','0','0','craft:recharge:remove','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2320,'充值订单','2300','5','recharge-order','craft/recharge/order/index','','',1,0,'C','0','0','craft:recharge:list','list','admin',sysdate(),'',null,'');
insert into sys_menu values(2330,'提现申请','2300','6','withdraw','craft/withdraw/index','','',1,0,'C','0','0','craft:withdraw:list','money','admin',sysdate(),'',null,'');
insert into sys_menu values(2331,'提现审核','2330','1','','','','',1,0,'F','0','0','craft:withdraw:review','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2332,'打款登记','2330','2','','','','',1,0,'F','0','0','craft:withdraw:pay','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2340,'协议管理','2200','3','agreement','craft/agreement/index','','',1,0,'C','0','0','craft:agreement:list','documentation','admin',sysdate(),'',null,'');
insert into sys_menu values(2341,'协议修改','2340','1','','','','',1,0,'F','0','0','craft:agreement:edit','#','admin',sysdate(),'',null,'');
