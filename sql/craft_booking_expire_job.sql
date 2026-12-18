-- 到店预约过期处理（PRD 7.10）：过了预约时段仍未到店的拼豆预约、未电话确认的美甲意向，由定时任务标记为已过期（EXPIRED）。
-- 在 craft_p1_booking.sql 之后执行。可重复执行：定时任务先删后插。执行后要重启后端，任务才会进调度。

-- 1. 预约状态增加「已过期」（只改字段注释，字段类型不变）
alter table craft_table_booking modify column status varchar(16) not null comment 'RESERVED待核销/CHECKED_IN已核销/COMPLETED已完成/CANCELLED已取消/EXPIRED已过期；美甲意向 INTENT待确认/CONFIRMED已确认';

-- 2. 定时任务：每 5 分钟处理一次
delete from sys_job where job_id = 109;
insert into sys_job(job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,remark) values
  (109,'预约过期处理','DEFAULT','craftTask.expireBookings()','0 */5 * * * ?','3','1','0','admin',sysdate(),'过了预约时段仍未到店的拼豆预约、未电话确认的美甲意向，标记为已过期');
