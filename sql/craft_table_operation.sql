-- 台位与预约增量脚本，仅新增业务表、种子数据和菜单。
create table craft_table_floor (
  floor_id bigint not null comment '楼层ID',
  floor_name varchar(30) not null comment '楼层名称',
  floor_no int not null comment '楼层序号',
  primary key (floor_id),
  unique key uk_craft_table_floor_no (floor_no)
) engine=InnoDB comment='台位楼层';

create table craft_table_area (
  area_id bigint not null auto_increment comment '区域ID',
  floor_id bigint not null comment '楼层ID',
  area_name varchar(50) not null comment '区域名称',
  sort_order int not null default 0 comment '排序',
  primary key (area_id),
  key idx_craft_table_area_floor (floor_id),
  constraint fk_craft_table_area_floor foreign key (floor_id) references craft_table_floor (floor_id)
) engine=InnoDB comment='台位区域';

create table craft_table_seat (
  seat_id bigint not null auto_increment comment '座位ID',
  floor_id bigint not null comment '楼层ID',
  area_id bigint not null comment '区域ID',
  seat_name varchar(50) not null comment '座位名称',
  x int not null comment '横坐标',
  y int not null comment '纵坐标',
  rotation int not null default 0 comment '旋转角度',
  width int not null comment '宽度',
  height int not null comment '高度',
  capacity int not null comment '容量',
  enabled tinyint(1) not null default 1 comment '是否启用',
  status varchar(16) not null default 'FREE' comment 'FREE/RESERVED/OCCUPIED/DISABLED',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime comment '更新时间',
  primary key (seat_id),
  unique key uk_craft_table_seat_name (seat_name),
  key idx_craft_table_seat_area (area_id),
  constraint fk_craft_table_seat_floor foreign key (floor_id) references craft_table_floor (floor_id),
  constraint fk_craft_table_seat_area foreign key (area_id) references craft_table_area (area_id)
) engine=InnoDB comment='门店座位';

create table craft_table_booking (
  booking_id bigint not null auto_increment comment '预约ID',
  seat_id bigint not null comment '座位ID',
  source varchar(20) not null comment 'MINI_PROGRAM/ADMIN',
  customer_name varchar(50) not null comment '客户姓名',
  phone varchar(20) not null comment '手机号',
  start_time datetime not null comment '开始时间',
  end_time datetime not null comment '结束时间',
  status varchar(16) not null comment 'RESERVED/CHECKED_IN/COMPLETED/CANCELLED',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime comment '更新时间',
  primary key (booking_id),
  key idx_craft_booking_seat_time (seat_id,start_time,end_time),
  key idx_craft_booking_phone (phone),
  constraint fk_craft_booking_seat foreign key (seat_id) references craft_table_seat (seat_id)
) engine=InnoDB comment='台位预约';

create table craft_table_session (
  session_id bigint not null auto_increment comment '开台ID',
  seat_id bigint not null comment '座位ID',
  booking_id bigint comment '预约ID',
  customer_name varchar(50) comment '客户姓名',
  phone varchar(20) comment '手机号',
  open_time datetime not null comment '开台时间',
  duration_minutes int default null comment '计时时长（分钟），NULL为全天不计时',
  planned_end_time datetime default null comment '计划结束时间，NULL为全天不计时',
  close_time datetime comment '结束时间',
  status varchar(10) not null comment 'OPEN/CLOSED',
  active_flag tinyint comment '活动记录唯一标记',
  create_by varchar(64) default '' comment '创建者',
  create_time datetime comment '创建时间',
  update_by varchar(64) default '' comment '更新者',
  update_time datetime comment '更新时间',
  primary key (session_id),
  unique key uk_craft_session_active (seat_id,active_flag),
  key idx_craft_session_booking (booking_id),
  constraint fk_craft_session_seat foreign key (seat_id) references craft_table_seat (seat_id),
  constraint fk_craft_session_booking foreign key (booking_id) references craft_table_booking (booking_id)
) engine=InnoDB comment='开台记录';

insert into craft_table_floor(floor_id,floor_name,floor_no) values (1,'一层',1),(2,'二层',2);
insert into craft_table_area(area_id,floor_id,area_name,sort_order) values (1,1,'临窗区',1),(2,1,'手作区',2),(3,2,'安静区',1),(4,2,'团体区',2);
insert into craft_table_seat(seat_id,floor_id,area_id,seat_name,x,y,rotation,width,height,capacity,enabled,status,create_by,create_time) values
  (1,1,1,'A01',40,40,0,100,70,2,1,'FREE','admin',sysdate()),
  (2,1,1,'A02',180,40,0,100,70,2,1,'FREE','admin',sysdate()),
  (3,1,2,'B01',60,180,90,120,80,4,1,'FREE','admin',sysdate()),
  (4,2,3,'C01',50,50,0,100,70,2,1,'FREE','admin',sysdate()),
  (5,2,4,'D01',200,120,0,160,100,6,1,'FREE','admin',sysdate()),
  (6,2,4,'D02',400,120,0,160,100,6,0,'DISABLED','admin',sysdate());

insert ignore into sys_menu values(2100,'门店运营','0','6','store',null,'','',1,0,'M','0','0','','shop','admin',sysdate(),'',null,'门店运营目录');
insert into sys_menu values(2101,'开台管理','2100','1','table','craft/table/index','','',1,0,'C','0','0','craft:table:list','table','admin',sysdate(),'',null,'台位、预约与开台管理');
insert into sys_menu values(2102,'台位列表','2101','1','','','','',1,0,'F','0','0','craft:table:list','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2103,'查看布局','2101','2','','','','',1,0,'F','0','0','craft:table:layout','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2104,'编辑布局','2101','3','','','','',1,0,'F','0','0','craft:table:edit','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2105,'开台','2101','4','','','','',1,0,'F','0','0','craft:table:open','#','admin',sysdate(),'',null,'');
insert into sys_menu values(2106,'结束台位','2101','5','','','','',1,0,'F','0','0','craft:table:close','#','admin',sysdate(),'',null,'');
