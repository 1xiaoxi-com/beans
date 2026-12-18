-- 第二期：余额账户与流水、储值渠道结算、后台手工调整、邀请绑定与开台返利、疑似刷单。
-- 可重复执行：列变更前先查 information_schema，建表使用 if not exists，菜单与参数先删后插。

-- 1. 余额账户：本金 / 赠送金 / 返利金分开记账（PRD 7.5.2）
create table if not exists craft_balance_account (
  member_id bigint not null comment '会员ID',
  principal decimal(12,2) not null default 0 comment '本金',
  gift decimal(12,2) not null default 0 comment '赠送金',
  rebate decimal(12,2) not null default 0 comment '返利金（撤销冲回时允许为负）',
  withdraw_frozen decimal(12,2) not null default 0 comment '提现冻结的本金（第三期）',
  gift_used decimal(12,2) not null default 0 comment '已使用且未扣回的赠送金（第三期提现扣回）',
  version int not null default 0 comment '版本号',
  create_time datetime default null comment '创建时间',
  update_time datetime default null comment '更新时间',
  primary key (member_id)
) engine=InnoDB comment='余额账户';

create table if not exists craft_balance_log (
  log_id bigint not null auto_increment comment '流水ID',
  member_id bigint not null comment '会员ID',
  biz_type varchar(20) not null comment '业务类型（SETTLE储值结算 SETTLE_REVOKE撤销退回 REBATE返利到账 REBATE_REVOKE返利冲回 ADJUST后台调整）',
  biz_no varchar(32) not null comment '业务单号',
  change_principal decimal(12,2) not null default 0 comment '本金变动',
  change_gift decimal(12,2) not null default 0 comment '赠送金变动',
  change_rebate decimal(12,2) not null default 0 comment '返利金变动',
  principal_after decimal(12,2) not null comment '变动后本金',
  gift_after decimal(12,2) not null comment '变动后赠送金',
  rebate_after decimal(12,2) not null comment '变动后返利金',
  title varchar(50) not null comment '展示标题',
  operator varchar(64) default '' comment '操作人',
  remark varchar(200) default null comment '备注',
  create_time datetime default null comment '时间',
  primary key (log_id),
  unique key uk_craft_balance_log_biz (biz_type, biz_no, member_id),
  key idx_craft_balance_log_member (member_id, log_id)
) engine=InnoDB comment='余额流水';

-- 2. 消费单记录储值扣款明细，撤销时按原明细退回
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_settlement' and column_name = 'deduct_principal');
set @sql := if(@exists = 0,
  "alter table craft_settlement add column deduct_gift decimal(10,2) not null default 0 comment '扣赠送金' after deduct_amount, add column deduct_rebate decimal(10,2) not null default 0 comment '扣返利金' after deduct_gift, add column deduct_principal decimal(10,2) not null default 0 comment '扣本金' after deduct_rebate",
  'select ''craft_settlement.deduct_principal already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 3. 邀请关系：一个会员只有一个邀请人，首次注册时绑定（PRD 7.6.2）
create table if not exists craft_invite (
  invitee_id bigint not null comment '被邀请会员ID',
  inviter_id bigint not null comment '邀请人会员ID',
  bind_time datetime not null comment '绑定时间',
  first_settle_id bigint default null comment '首次到店消费单ID',
  first_settle_time datetime default null comment '首次到店时间',
  risk_status varchar(10) not null default 'NORMAL' comment '风控状态（NORMAL正常 SUSPECT疑似刷单 PASSED审核通过 REJECTED已作废）',
  risk_reason varchar(200) default null comment '疑似刷单原因',
  review_by varchar(64) default null comment '审核人',
  review_time datetime default null comment '审核时间',
  review_remark varchar(200) default null comment '审核备注',
  primary key (invitee_id),
  key idx_craft_invite_inviter (inviter_id, bind_time),
  key idx_craft_invite_risk (risk_status)
) engine=InnoDB comment='邀请关系';

create table if not exists craft_rebate (
  rebate_id bigint not null auto_increment comment '返利ID',
  invitee_id bigint not null comment '被邀请会员ID',
  inviter_id bigint not null comment '邀请人会员ID',
  settle_id bigint not null comment '消费单ID',
  settle_no varchar(32) not null comment '消费单号',
  rebate_type varchar(10) not null comment '返利类型（FIRST首次到店 CONTINUE持续返利）',
  pay_channel varchar(16) not null comment '结算支付渠道',
  base_amount decimal(10,2) not null default 0 comment '计算基数（套餐储值价合计）',
  rate decimal(5,2) default null comment '返利比例（%），首次到店为空',
  amount decimal(10,2) not null comment '返利金额',
  newcomer_points int not null default 0 comment '被邀请人新人礼积分（仅首次到店）',
  rule_snapshot varchar(500) not null comment '规则快照（JSON）',
  status varchar(10) not null comment '状态（GRANTED已发放 PENDING待审核 REVOKED已冲回 VOIDED已作废）',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default null comment '最后处理人',
  update_time datetime default null comment '最后处理时间',
  primary key (rebate_id),
  unique key uk_craft_rebate_settle (settle_id),
  key idx_craft_rebate_inviter (inviter_id, rebate_id),
  key idx_craft_rebate_invitee (invitee_id)
) engine=InnoDB comment='返利记录';

-- 4. 业务规则：邀请返利（PRD 7.6.3、8.8）
delete from sys_config where config_key like 'craft.invite.%';
insert into sys_config(config_name,config_key,config_value,config_type,create_by,create_time,remark) values
  ('首次到店奖励（元）','craft.invite.firstReward','10','N','admin',sysdate(),'被邀请人首次开台结算完成，邀请人获得的固定返利金'),
  ('新人礼积分','craft.invite.newcomerPoints','50','N','admin',sysdate(),'被邀请人首次开台结算完成，被邀请人获得的积分'),
  ('持续返利比例 · 储值（%）','craft.invite.rate.STORED','10','N','admin',sysdate(),'被邀请人之后每次结算：套餐储值价合计 × 比例'),
  ('持续返利比例 · 美团（%）','craft.invite.rate.MEITUAN','10','N','admin',sysdate(),'美团渠道结算时的返利比例'),
  ('持续返利比例 · 抖音（%）','craft.invite.rate.DOUYIN','10','N','admin',sysdate(),'抖音渠道结算时的返利比例'),
  ('持续返利比例 · 现场支付（%）','craft.invite.rate.ONSITE','10','N','admin',sysdate(),'现场支付渠道结算时的返利比例'),
  ('每个被邀请人返利次数上限','craft.invite.maxTimes','0','N','admin',sysdate(),'含首次到店奖励，0 表示不限'),
  ('返利有效天数','craft.invite.maxDays','0','N','admin',sysdate(),'自绑定之日起多少天内的消费产生返利，0 表示不限'),
  ('疑似刷单 · 统计时长（分钟）','craft.invite.risk.windowMinutes','60','N','admin',sysdate(),'在该时长内同一邀请人邀请注册人数超过上限即标记疑似刷单'),
  ('疑似刷单 · 邀请人数上限','craft.invite.risk.maxInvites','5','N','admin',sysdate(),'统计时长内允许的邀请注册人数'),
  ('疑似刷单 · 注册后最短首单间隔（分钟）','craft.invite.risk.quickSettleMinutes','10','N','admin',sysdate(),'被邀请人注册后在该时长内完成首次结算即标记疑似刷单');

-- 5. 菜单：会员管理目录（PRD 5.2 / 8.1：会员列表移入）、邀请返利目录
delete from sys_role_menu where menu_id in (2135,2136,2137,2138,2139,2300,2301,2302,2303,2304,2305,2306);
delete from sys_menu where menu_id in (2135,2136,2137,2138,2139,2300,2301,2302,2303,2304,2305,2306);
insert into sys_menu values(2300,'会员管理','0','7','members',null,'','',1,0,'M','0','0','','peoples','admin',sysdate(),'',null,'会员、余额、积分');
update sys_menu set menu_name='会员列表', parent_id=2300, order_num=1, remark='会员查询、停用、识别、手工调整' where menu_id=2130;
insert into sys_menu values(2135,'手工调整','2130','5','','','','',1,0,'F','0','0','craft:member:adjust','#','admin',sysdate(),'',null,'调整余额或积分，必须填写原因');
insert into sys_menu values(2136,'余额流水','2300','2','balance','craft/member/balance/index','','',1,0,'C','0','0','craft:member:balance','money','admin',sysdate(),'',null,'余额流水查询与导出');
insert into sys_menu values(2137,'流水导出','2136','1','','','','',1,0,'F','0','0','craft:member:export','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2138,'积分流水','2300','3','points','craft/member/points/index','','',1,0,'C','0','0','craft:member:points','star','admin',sysdate(),'',null,'积分流水查询与导出');
insert into sys_menu values(2139,'流水导出','2138','1','','','','',1,0,'F','0','0','craft:member:export','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2301,'邀请返利','0','8','invite',null,'','',1,0,'M','0','0','','link','admin',sysdate(),'',null,'邀请关系、返利记录、疑似刷单');
insert into sys_menu values(2302,'邀请关系','2301','1','relation','craft/invite/relation/index','','',1,0,'C','0','0','craft:invite:list','tree','admin',sysdate(),'',null,'');
insert into sys_menu values(2303,'返利记录','2301','2','rebate','craft/invite/rebate/index','','',1,0,'C','0','0','craft:invite:list','list','admin',sysdate(),'',null,'');
insert into sys_menu values(2304,'疑似刷单','2301','3','risk','craft/invite/risk/index','','',1,0,'C','0','0','craft:invite:list','bug','admin',sysdate(),'',null,'被风控标记的邀请关系，人工审核后补发或作废');
insert into sys_menu values(2305,'刷单审核','2302','1','','','','',1,0,'F','0','0','craft:invite:review','#','admin',sysdate(),'',null,'');
