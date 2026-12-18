-- 小程序用户增量脚本：微信登录用户表与后台菜单。
create table craft_member (
  member_id bigint not null auto_increment comment '用户ID',
  openid varchar(64) not null comment '小程序OpenID',
  unionid varchar(64) default null comment '开放平台UnionID',
  nickname varchar(30) not null default '' comment '昵称',
  avatar varchar(255) not null default '' comment '头像地址',
  phone varchar(20) default null comment '绑定手机号（不含区号）',
  country_code varchar(8) default null comment '手机号区号',
  phone_bind_time datetime default null comment '手机号绑定时间',
  status char(1) not null default '0' comment '状态（0正常 1停用）',
  last_login_time datetime default null comment '最后登录时间',
  last_login_ip varchar(128) default '' comment '最后登录IP',
  create_time datetime default null comment '注册时间',
  update_time datetime default null comment '更新时间',
  primary key (member_id),
  unique key uk_craft_member_openid (openid),
  key idx_craft_member_unionid (unionid),
  key idx_craft_member_phone (phone)
) engine=InnoDB comment='小程序用户';

delete from sys_menu where menu_id in (2130,2131,2132);
insert ignore into sys_menu values(2100,'门店运营','0','6','store',null,'','',1,0,'M','0','0','','shop','admin',sysdate(),'',null,'门店运营目录');
insert into sys_menu values(2130,'小程序用户','2100','8','member','craft/member/index','','',1,0,'C','0','0','craft:member:list','peoples','admin',sysdate(),'',null,'微信登录用户查询与停用');
insert into sys_menu values(2131,'用户查询','2130','1','','','','',1,0,'F','0','0','craft:member:list','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2132,'用户停用','2130','2','','','','',1,0,'F','0','0','craft:member:edit','#','admin',sysdate(),'',null,'');
