-- 第三期 3.4：微信支付充值的定时任务（PRD 7.5.1）。
-- 可重复执行：定时任务先删后插。
-- 微信支付未开通（wechat.pay.* 未配置）时 closeExpiredRecharges 直接返回，不会影响其他业务。

delete from sys_job where job_id = 107;
insert into sys_job(job_id,job_name,job_group,invoke_target,cron_expression,misfire_policy,concurrent,status,create_by,create_time,remark) values
  (107,'充值订单超时关闭','DEFAULT','craftTask.closeExpiredRecharges()','0 */5 * * * ?','3','1','0','admin',sysdate(),'待支付超过 15 分钟的充值订单：先向微信查单，已支付则补单入账，否则关单');
