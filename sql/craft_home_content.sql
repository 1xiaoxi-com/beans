-- 首页内容增量脚本：小程序轮播图、公告，以及「内容管理」菜单。
-- 种子数据迁移自小程序原有的本地演示数据（common/data.js 的 ACTIVITIES / NOTICES）。

create table craft_banner (
  banner_id bigint not null auto_increment comment '轮播图ID',
  title varchar(50) not null comment '标题',
  sub_title varchar(100) not null default '' comment '副标题',
  tag varchar(4) not null default '' comment '角标（如：热、荐、惠）',
  image_url varchar(255) not null default '' comment '背景图片（为空时使用渐变色）',
  bg_start varchar(9) not null default '#4DA3FF' comment '渐变起始色',
  bg_end varchar(9) not null default '#007AFF' comment '渐变结束色',
  link_type varchar(10) not null default 'NONE' comment '跳转类型（NONE不跳转 PAGE小程序页面）',
  link_url varchar(255) not null default '' comment '跳转页面路径',
  sort_order int not null default 0 comment '排序（越小越靠前）',
  status char(1) not null default '1' comment '状态（0上架 1下架）',
  start_time datetime default null comment '展示开始时间（为空不限）',
  end_time datetime default null comment '展示结束时间（为空不限）',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (banner_id),
  key idx_craft_banner_status_sort (status, sort_order)
) engine=InnoDB comment='小程序首页轮播图';

create table craft_notice (
  notice_id bigint not null auto_increment comment '公告ID',
  content varchar(100) not null comment '公告内容（首页滚动显示）',
  link_type varchar(10) not null default 'NONE' comment '跳转类型（NONE不跳转 PAGE小程序页面）',
  link_url varchar(255) not null default '' comment '跳转页面路径',
  sort_order int not null default 0 comment '排序（越小越靠前）',
  status char(1) not null default '1' comment '状态（0上架 1下架）',
  start_time datetime default null comment '展示开始时间（为空不限）',
  end_time datetime default null comment '展示结束时间（为空不限）',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (notice_id),
  key idx_craft_notice_status_sort (status, sort_order)
) engine=InnoDB comment='小程序首页公告';

insert into craft_banner(title,sub_title,tag,bg_start,bg_end,link_type,link_url,sort_order,status,create_by,create_time) values
('新店开业 全场 8 折','活动时间至本月底，活动不与其他优惠同享','热','#4DA3FF','#D6E8FF','NONE','',1,'0','admin',sysdate()),
('会员储值 充300送50','储值即享会员价，预约同款优先排号','荐','#2D6CDF','#6BB6FF','NONE','',2,'0','admin',sysdate()),
('老带新到店 双方立减 20','老会员带新客到店，双方结算时各减 20 元','惠','#66B5FF','#8FD3F4','NONE','',3,'0','admin',sysdate());

insert into craft_notice(content,link_type,link_url,sort_order,status,create_by,create_time) values
('【新店活动】开业首周，全场拼豆耗材 8 折，款式到店做再享立减 30 元','PAGE','/pages/reward/reward',1,'0','admin',sysdate()),
('【会员通知】充值 300 送 50；充值 500 送 100，会员价预约同款优先排号','NONE','',2,'0','admin',sysdate()),
('【上新通知】猫眼渐变 · 秋冬美甲系列已上线，欢迎到店体验','NONE','',3,'0','admin',sysdate()),
('【温馨提示】到店请提前 30 分钟出示预约核销码，迟到会顺延至下一时段','NONE','',4,'0','admin',sysdate());

-- 菜单：内容管理（一级） → 轮播图管理、公告管理
delete from sys_menu where menu_id in (2200,2210,2211,2212,2213,2214,2220,2221,2222,2223,2224);
insert into sys_menu values(2200,'内容管理','0','5','content',null,'','',1,0,'M','0','0','','documentation','admin',sysdate(),'',null,'小程序首页内容管理目录');
insert into sys_menu values(2210,'轮播图管理','2200','1','banner','craft/content/banner/index','','',1,0,'C','0','0','craft:banner:list','star','admin',sysdate(),'',null,'小程序首页活动轮播图');
insert into sys_menu values(2211,'轮播图查询','2210','1','','','','',1,0,'F','0','0','craft:banner:query','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2212,'轮播图新增','2210','2','','','','',1,0,'F','0','0','craft:banner:add','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2213,'轮播图修改','2210','3','','','','',1,0,'F','0','0','craft:banner:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2214,'轮播图删除','2210','4','','','','',1,0,'F','0','0','craft:banner:remove','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2220,'公告管理','2200','2','notice','craft/content/notice/index','','',1,0,'C','0','0','craft:notice:list','message','admin',sysdate(),'',null,'小程序首页滚动公告');
insert into sys_menu values(2221,'公告查询','2220','1','','','','',1,0,'F','0','0','craft:notice:query','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2222,'公告新增','2220','2','','','','',1,0,'F','0','0','craft:notice:add','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2223,'公告修改','2220','3','','','','',1,0,'F','0','0','craft:notice:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2224,'公告删除','2220','4','','','','',1,0,'F','0','0','craft:notice:remove','#','admin',sysdate(),'',null,'');
