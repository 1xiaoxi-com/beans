-- 第三期 3.6：提现微信原路退款（PRD 7.5.2 第 6 条）。
-- 可重复执行：加列、加索引先判断是否存在，定时任务先删后插。

set @c := (select count(1) from information_schema.columns where table_schema = database() and table_name = 'craft_withdraw_item' and column_name = 'fail_reason');
set @s := if(@c = 0, 'alter table craft_withdraw_item add column fail_reason varchar(100) default null comment ''微信退款失败原因'' after refund_no', 'select 1');
prepare st from @s; execute st; deallocate prepare st;

set @c := (select count(1) from information_schema.statistics where table_schema = database() and table_name = 'craft_withdraw_item' and index_name = 'uk_craft_withdraw_item_refund_no');
set @s := if(@c = 0, 'alter table craft_withdraw_item add unique key uk_craft_withdraw_item_refund_no (refund_no)', 'select 1');
prepare st from @s; execute st; deallocate prepare st;

alter table craft_withdraw_item modify status varchar(10) not null comment '状态（PENDING待处理 PROCESSING退款中 SUCCESS已到账 FAILED失败）';

delete from sys_job where job_id = 108;
insert into sys_job(job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,remark) values
  (108,'提现退款状态补查','DEFAULT','craftTask.syncWithdrawRefunds()','0 */5 * * * ?','3','1','0','admin',sysdate(),'退款中超过 2 分钟的提现明细：向微信查退款单，补上丢失的退款回调；微信支付未开通时不做任何事');
