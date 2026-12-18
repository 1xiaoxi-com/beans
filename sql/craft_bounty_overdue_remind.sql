-- 悬赏制作超期提醒（PRD 7.7.4）：制作中的悬赏超过截止时间还没有寄存到店，站内消息提醒发布人和接单人。
-- 在 craft_phase4_bounty.sql 之后执行。可重复执行：加列前先查 information_schema，定时任务先删后插。
-- 要先部署带 craftTask.remindOverdueBounties() 的后端再执行本脚本；执行后要重启后端，任务才会进调度。
-- 回退到没有这个方法的旧后端时，要把定时任务 110 删掉，否则每 10 分钟报一次错。

-- 1. 记录已经提醒过的截止时间：每个截止时间只提醒一次，延期后截止时间变了，再超期会再提醒
set @exists := (select count(1) from information_schema.columns
  where table_schema = database() and table_name = 'craft_bounty' and column_name = 'overdue_remind_deadline');
set @sql := if(@exists = 0,
  "alter table craft_bounty add column overdue_remind_deadline datetime default null comment '已发过超期提醒的截止时间'",
  'select ''craft_bounty.overdue_remind_deadline already exists''');
prepare stmt from @sql; execute stmt; deallocate prepare stmt;

-- 2. 定时任务：每 10 分钟处理一次
delete from sys_job where job_id = 110;
insert into sys_job(job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,remark) values
  (110,'悬赏超期提醒','DEFAULT','craftTask.remindOverdueBounties()','0 */10 * * * ?','3','1','0','admin',sysdate(),'制作中的悬赏超过截止时间还没有寄存，站内消息提醒发布人和接单人，每个截止时间只提醒一次');
