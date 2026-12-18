-- 第四期：拼豆悬赏、排行榜、称号（PRD 7.7、7.8、8.6）。
-- 可重复执行：列变更前先查 information_schema，建表使用 if not exists，种子数据用 insert ignore，菜单与参数先删后插。

-- 1. 会员：信用分、禁止发布接单截止时间、违约次数、佩戴称号
set @exists := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_member' and column_name = 'credit_score');
set @sql := if(@exists = 0,
  "alter table craft_member add column credit_score int not null default 100 comment '信用分' after register_scene, add column banned_until datetime default null comment '禁止发布和接单截止时间' after credit_score, add column default_count int not null default 0 comment '违约次数' after banned_until, add column worn_title_id bigint default null comment '佩戴的会员称号ID（craft_member_title），空为默认最高等级称号' after default_count",
  'select ''craft_member.credit_score already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 2. 悬赏
create table if not exists craft_bounty (
  bounty_id bigint not null auto_increment comment '悬赏ID',
  bounty_no varchar(32) not null comment '悬赏编号',
  publisher_id bigint not null comment '发布人',
  title varchar(50) not null comment '标题',
  requirement varchar(1000) not null comment '制作要求',
  images varchar(2000) not null comment '参考图，逗号分隔，1-9 张',
  difficulty varchar(10) not null comment '难度（EASY入门 MEDIUM进阶 HARD高难）',
  bead_size varchar(20) not null comment '豆子规格，如 2.6mm、5.0mm',
  finished_size varchar(50) default '' comment '成品尺寸',
  product_form varchar(20) not null comment '成品形式，如挂件、冰箱贴、框画',
  reward int not null comment '奖励积分（已冻结）',
  service_rate decimal(5,2) not null default 0 comment '平台服务费比例（%），发布时快照',
  deadline datetime not null comment '截止时间：完成并寄存到店的最晚时间',
  material_mode varchar(10) not null comment '材料方式（SELF接单人自备 PUBLISHER发布人提供）',
  take_mode varchar(10) not null comment '接单方式（SELECT发布人选定 FIRST先到先得）',
  taker_id bigint default null comment '接单人',
  taken_time datetime default null comment '锁定接单人时间',
  started_time datetime default null comment '开始制作时间，开始后放弃计违约',
  status varchar(16) not null comment '状态（REVIEWING待审核 OPEN待接单 MAKING制作中 ACCEPTING待验收 APPEALING申诉中 DONE已完成 REJECTED已拒绝 CANCELLED已取消 EXPIRED已过期）',
  security_result varchar(500) default null comment '内容安全检测结果',
  review_by varchar(64) default null comment '审核人',
  review_time datetime default null comment '审核时间',
  reject_reason varchar(200) default null comment '拒绝原因',
  material_deposited tinyint(1) not null default 0 comment '发布人材料已寄存',
  material_picked tinyint(1) not null default 0 comment '接单人已领取材料',
  deposit_time datetime default null comment '成品寄存时间，自动确认从此起算',
  cancel_request_by varchar(10) default null comment '协商取消发起方（PUBLISHER / TAKER）',
  extend_deadline datetime default null comment '发布人申请延期到的时间，等待接单人同意',
  taker_points int default null comment '结算给接单人的积分（已扣服务费）',
  fee_points int default null comment '服务费积分',
  refund_points int default null comment '退回发布人的积分',
  finish_type varchar(10) default null comment '完成方式（ACCEPT验收通过 AUTO超时自动 RULING仲裁）',
  finish_time datetime default null comment '完成或关闭时间',
  close_reason varchar(200) default null comment '取消、过期、强制关闭原因',
  create_time datetime default null comment '发布时间',
  update_time datetime default null comment '更新时间',
  primary key (bounty_id),
  unique key uk_craft_bounty_no (bounty_no),
  key idx_craft_bounty_status (status, create_time),
  key idx_craft_bounty_publisher (publisher_id, status),
  key idx_craft_bounty_taker (taker_id, status)
) engine=InnoDB comment='拼豆悬赏';

create table if not exists craft_bounty_apply (
  apply_id bigint not null auto_increment comment '申请ID',
  bounty_id bigint not null comment '悬赏ID',
  member_id bigint not null comment '申请人',
  note varchar(100) default '' comment '申请说明',
  status varchar(12) not null comment '状态（APPLIED已申请 SELECTED已选中 UNSELECTED未选中 WITHDRAWN已撤回 ABANDONED已放弃）',
  create_time datetime default null comment '申请时间',
  update_time datetime default null comment '更新时间',
  primary key (apply_id),
  unique key uk_craft_bounty_apply (bounty_id, member_id),
  key idx_craft_bounty_apply_member (member_id, status)
) engine=InnoDB comment='悬赏接单申请';

create table if not exists craft_bounty_progress (
  progress_id bigint not null auto_increment comment '进度ID',
  bounty_id bigint not null comment '悬赏ID',
  member_id bigint not null comment '提交人（接单人）',
  images varchar(2000) default '' comment '进度照片，逗号分隔，最多 9 张',
  percent int not null comment '完成比例 0-100',
  note varchar(200) default '' comment '说明',
  create_time datetime default null comment '提交时间',
  primary key (progress_id),
  key idx_craft_bounty_progress (bounty_id, progress_id)
) engine=InnoDB comment='悬赏制作进度，提交后不可修改删除';

create table if not exists craft_bounty_deposit (
  deposit_id bigint not null auto_increment comment '寄存记录ID',
  bounty_id bigint not null comment '悬赏ID',
  kind varchar(16) not null comment '类型（PRODUCT_IN成品寄存 PRODUCT_OUT成品交付 MATERIAL_IN材料寄存 MATERIAL_OUT材料领取）',
  member_id bigint not null comment '交付或领取的会员',
  images varchar(1000) default '' comment '登记照片',
  remark varchar(200) default '' comment '备注',
  operator varchar(64) not null comment '登记店员',
  create_time datetime default null comment '登记时间',
  primary key (deposit_id),
  key idx_craft_bounty_deposit (bounty_id)
) engine=InnoDB comment='悬赏寄存记录';

create table if not exists craft_bounty_appeal (
  appeal_id bigint not null auto_increment comment '申诉ID',
  bounty_id bigint not null comment '悬赏ID',
  initiator_id bigint not null comment '发起人',
  initiator_role varchar(10) not null comment '发起方（PUBLISHER / TAKER）',
  appeal_type varchar(16) not null comment '类型（MISMATCH成品不符 OVERDUE超时未交付 MATERIAL材料损坏或遗失 OTHER其他）',
  from_status varchar(16) not null comment '申诉前的悬赏状态',
  status varchar(10) not null comment '状态（OPEN处理中 RULED已仲裁）',
  result varchar(10) default null comment '仲裁结果（CONTINUE继续履约 EXTEND延期 REFUND全额退回 PAY全额结算 SPLIT按比例分配）',
  fault_party varchar(10) default null comment '违约方（NONE / PUBLISHER / TAKER）',
  taker_points int default null comment '分给接单人的积分（扣服务费前）',
  new_deadline datetime default null comment '延期后的截止时间',
  ruling_reason varchar(500) default null comment '仲裁理由',
  ruling_by varchar(64) default null comment '仲裁人',
  ruling_time datetime default null comment '仲裁时间',
  create_time datetime default null comment '发起时间',
  primary key (appeal_id),
  key idx_craft_bounty_appeal (bounty_id),
  key idx_craft_bounty_appeal_status (status)
) engine=InnoDB comment='悬赏申诉';

create table if not exists craft_bounty_evidence (
  evidence_id bigint not null auto_increment comment '证据ID',
  appeal_id bigint not null comment '申诉ID',
  member_id bigint not null comment '提交人',
  role varchar(10) not null comment '提交方（PUBLISHER / TAKER）',
  content varchar(500) not null comment '陈述',
  images varchar(2000) default '' comment '图片证据',
  create_time datetime default null comment '提交时间',
  primary key (evidence_id),
  key idx_craft_bounty_evidence (appeal_id)
) engine=InnoDB comment='申诉陈述与证据';

create table if not exists craft_bounty_review (
  review_id bigint not null auto_increment comment '评价ID',
  bounty_id bigint not null comment '悬赏ID',
  reviewer_id bigint not null comment '评价人',
  reviewee_id bigint not null comment '被评价人',
  reviewer_role varchar(10) not null comment '评价方（PUBLISHER / TAKER）',
  stars int not null comment '星级 1-5',
  tags varchar(200) default '' comment '标签，逗号分隔',
  create_time datetime default null comment '评价时间',
  primary key (review_id),
  unique key uk_craft_bounty_review (bounty_id, reviewer_id)
) engine=InnoDB comment='悬赏互评';

-- 3. 经验值与信用分
create table if not exists craft_exp_log (
  log_id bigint not null auto_increment comment '流水ID',
  member_id bigint not null comment '会员',
  role varchar(10) not null comment '角色（TAKER接单 PUBLISHER发布）',
  bounty_id bigint not null comment '悬赏ID',
  exp int not null comment '经验值',
  create_time datetime not null comment '时间（榜单按此统计周期）',
  primary key (log_id),
  unique key uk_craft_exp_log (bounty_id, member_id, role),
  key idx_craft_exp_log_time (create_time, role)
) engine=InnoDB comment='悬赏经验值流水';

create table if not exists craft_credit_log (
  log_id bigint not null auto_increment comment '流水ID',
  member_id bigint not null comment '会员',
  change_value int not null comment '变动',
  score_after int not null comment '变动后信用分',
  reason varchar(100) not null comment '原因',
  bounty_id bigint default null comment '关联悬赏',
  operator varchar(64) default '' comment '操作人',
  create_time datetime default null comment '时间',
  primary key (log_id),
  key idx_craft_credit_log_member (member_id, log_id)
) engine=InnoDB comment='信用分流水';

-- 4. 称号与榜单存档
create table if not exists craft_title (
  title_id bigint not null auto_increment comment '称号ID',
  name varchar(30) not null comment '名称；荣誉称号为模板，{period} 替换为周期如「10月」「Q4」，{rank} 替换为名次',
  type varchar(10) not null comment '类型（LEVEL等级 HONOR荣誉 ASSIGNED指定）',
  color varchar(20) not null default '#409EFF' comment '展示颜色',
  exp_threshold int default null comment '等级称号：累计经验值门槛',
  board varchar(10) default null comment '荣誉称号：榜单（TAKER接单榜 PUBLISHER发布榜）',
  period varchar(10) default null comment '荣誉称号：周期（MONTH / QUARTER）',
  valid_days int default null comment '指定称号：有效天数，空为永久',
  status char(1) not null default '0' comment '状态（0启用 1停用）',
  sort_order int not null default 0 comment '排序',
  create_time datetime default null comment '创建时间',
  update_time datetime default null comment '更新时间',
  primary key (title_id)
) engine=InnoDB comment='称号';

create table if not exists craft_member_title (
  id bigint not null auto_increment comment 'ID',
  member_id bigint not null comment '会员',
  title_id bigint not null comment '称号ID',
  title_name varchar(30) not null comment '称号名称快照（荣誉称号为渲染后的名称）',
  type varchar(10) not null comment '类型快照',
  color varchar(20) not null comment '颜色快照',
  source varchar(10) not null comment '获得方式（LEVEL升级 RANK榜单 ASSIGN后台授予）',
  period_key varchar(10) default null comment '荣誉称号对应周期，如 2026-10、2026-Q4',
  grant_by varchar(64) default '' comment '授予人',
  grant_time datetime not null comment '获得时间',
  expire_time datetime default null comment '过期时间，空为永久',
  revoked tinyint(1) not null default 0 comment '已收回',
  primary key (id),
  key idx_craft_member_title (member_id, revoked),
  key idx_craft_member_title_expire (expire_time)
) engine=InnoDB comment='会员称号';

create table if not exists craft_rank_archive (
  archive_id bigint not null auto_increment comment 'ID',
  period_type varchar(10) not null comment '周期类型（MONTH / QUARTER）',
  period_key varchar(10) not null comment '周期，如 2026-10、2026-Q4',
  board varchar(10) not null comment '榜单（TAKER / PUBLISHER）',
  rank_no int not null comment '名次',
  member_id bigint not null comment '会员',
  exp_value int not null comment '经验值',
  done_count int not null comment '完成数',
  reward_points int not null default 0 comment '奖励积分',
  reward_status varchar(10) not null comment '奖励状态（NONE无奖励 PENDING待发放 GRANTED已发放 REVOKED已撤回）',
  reward_by varchar(64) default null comment '发放或撤回人',
  reward_time datetime default null comment '发放或撤回时间',
  create_time datetime default null comment '存档时间',
  primary key (archive_id),
  unique key uk_craft_rank_archive (period_key, board, rank_no),
  key idx_craft_rank_archive_member (member_id)
) engine=InnoDB comment='榜单存档';

insert ignore into craft_title(title_id,name,type,color,exp_threshold,board,period,valid_days,status,sort_order,create_time) values
  (1,'拼豆新手','LEVEL','#909399',0,null,null,null,'0',1,now()),
  (2,'拼豆学徒','LEVEL','#67C23A',200,null,null,null,'0',2,now()),
  (3,'拼豆达人','LEVEL','#409EFF',1000,null,null,null,'0',3,now()),
  (4,'拼豆大师','LEVEL','#9B59B6',3000,null,null,null,'0',4,now()),
  (5,'拼豆宗师','LEVEL','#E6A23C',10000,null,null,null,'0',5,now()),
  (11,'{period}接单王','HONOR','#F56C6C',null,'TAKER','MONTH',null,'0',11,now()),
  (12,'{period}发布达人','HONOR','#FF9500',null,'PUBLISHER','MONTH',null,'0',12,now()),
  (13,'{period} 拼豆之星','HONOR','#E6A23C',null,'TAKER','QUARTER',null,'0',13,now()),
  (14,'{period} 最佳发布人','HONOR','#D4A017',null,'PUBLISHER','QUARTER',null,'0',14,now()),
  (21,'官方认证拼手','ASSIGNED','#007AFF',null,null,null,null,'0',21,now()),
  (22,'店长推荐','ASSIGNED','#FF6A3D',null,null,null,null,'0',22,now());

-- 5. 业务规则（PRD 7.7、7.8 建议值）
delete from sys_config where config_key like 'craft.bounty.%' or config_key like 'craft.credit.%' or config_key like 'craft.rank.%';
insert into sys_config(config_name,config_key,config_value,config_type,create_by,create_time,remark) values
  ('最低奖励积分','craft.bounty.minReward','50','N','admin',sysdate(),'发布悬赏的奖励积分下限'),
  ('平台服务费比例（%）','craft.bounty.serviceRate','0','N','admin',sysdate(),'结算时从接单人所得中扣除的比例，发布时快照'),
  ('同时进行中的发布上限','craft.bounty.maxPublishing','5','N','admin',sysdate(),'待审核、待接单、制作中、待验收、申诉中的发布数'),
  ('同时进行中的接单上限','craft.bounty.maxTaking','3','N','admin',sysdate(),'制作中、待验收、申诉中的接单数'),
  ('自动确认天数','craft.bounty.autoConfirmDays','7','N','admin',sysdate(),'成品寄存后发布人未验收也未申诉，到期自动确认完成'),
  ('接单人经验值倍数','craft.bounty.takerExpRate','1','N','admin',sysdate(),'接单人经验值 = 奖励积分 × 倍数'),
  ('发布人经验值倍数','craft.bounty.publisherExpRate','0.2','N','admin',sysdate(),'发布人经验值 = 奖励积分 × 倍数，向下取整'),
  ('违约扣信用分','craft.credit.defaultPenalty','10','N','admin',sysdate(),'开始制作后放弃、被仲裁为违约方时扣除'),
  ('信用分阈值','craft.credit.threshold','60','N','admin',sysdate(),'信用分低于该值时禁止发布和接单'),
  ('禁止天数','craft.credit.banDays','30','N','admin',sysdate(),'信用分低于阈值后禁止发布和接单的天数'),
  ('月榜第一名奖励积分','craft.rank.reward1','500','N','admin',sysdate(),''),
  ('月榜第二名奖励积分','craft.rank.reward2','300','N','admin',sysdate(),''),
  ('月榜第三名奖励积分','craft.rank.reward3','200','N','admin',sysdate(),''),
  ('榜单奖励自动发放','craft.rank.autoGrant','1','N','admin',sysdate(),'1 自动发放；0 结算后记为待发放，在后台排行榜人工确认');

-- 6. 定时任务（若依 Quartz，可在「系统监控 → 定时任务」暂停或手动执行）
delete from sys_job where job_id in (101,102,103,104);
insert into sys_job(job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,remark) values
  (101,'悬赏过期退回','DEFAULT','craftTask.expireBounties()','0 */5 * * * ?','3','1','0','admin',sysdate(),'待审核、待接单的悬赏超过截止时间，退回冻结积分'),
  (102,'悬赏自动确认','DEFAULT','craftTask.autoConfirmBounties()','0 */10 * * * ?','3','1','0','admin',sysdate(),'成品寄存超过自动确认天数且未申诉，自动完成结算'),
  (103,'榜单结算','DEFAULT','craftTask.settleRanks()','0 5 0 1 * ?','3','1','0','admin',sysdate(),'每月 1 日结算上月月榜；季度首月同时结算上季季榜'),
  (104,'称号过期','DEFAULT','craftTask.expireTitles()','0 10 0 * * ?','3','1','0','admin',sysdate(),'过期的荣誉、指定称号自动取消佩戴');

-- 7. 菜单
delete from sys_role_menu where menu_id between 2400 and 2429;
delete from sys_menu where menu_id between 2400 and 2429;
insert into sys_menu values(2400,'拼豆悬赏','0','9','bounty',null,'','',1,0,'M','0','0','','star','admin',sysdate(),'',null,'悬赏审核、寄存、申诉、排行榜、称号');
insert into sys_menu values(2401,'悬赏审核','2400','1','review','craft/bounty/review/index','','',1,0,'C','0','0','craft:bounty:list','eye-open','admin',sysdate(),'',null,'');
insert into sys_menu values(2402,'悬赏列表','2400','2','list','craft/bounty/list/index','','',1,0,'C','0','0','craft:bounty:list','list','admin',sysdate(),'',null,'');
insert into sys_menu values(2403,'寄存登记','2400','3','deposit','craft/bounty/deposit/index','','',1,0,'C','0','0','craft:bounty:deposit','shopping','admin',sysdate(),'',null,'');
insert into sys_menu values(2404,'申诉处理','2400','4','appeal','craft/bounty/appeal/index','','',1,0,'C','0','0','craft:bounty:list','message','admin',sysdate(),'',null,'');
insert into sys_menu values(2405,'排行榜','2400','5','rank','craft/bounty/rank/index','','',1,0,'C','0','0','craft:bounty:list','chart','admin',sysdate(),'',null,'');
insert into sys_menu values(2406,'称号管理','2400','6','title','craft/bounty/title/index','','',1,0,'C','0','0','craft:title:list','skill','admin',sysdate(),'',null,'');
insert into sys_menu values(2410,'审核','2401','1','','','','',1,0,'F','0','0','craft:bounty:review','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2411,'强制关闭','2402','1','','','','',1,0,'F','0','0','craft:bounty:close','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2412,'仲裁','2404','1','','','','',1,0,'F','0','0','craft:bounty:arbitrate','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2413,'奖励发放撤回','2405','1','','','','',1,0,'F','0','0','craft:rank:reward','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2414,'称号修改','2406','1','','','','',1,0,'F','0','0','craft:title:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2415,'授予收回','2406','2','','','','',1,0,'F','0','0','craft:title:grant','#','admin',sysdate(),'',null,'');
