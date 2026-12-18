-- 结算按钮权限细分（PRD 第 3 节第 1 条）：储值扣款、改选套餐单独授权。
-- 新增两个按钮权限，挂在「门店运营 → 开台管理」下，和「结束台位」并列：
--   craft:settle:stored  结算时选「储值」从会员余额扣款
--   craft:settle:change  结算时把系统匹配的套餐改成其他套餐（拼豆台位）
-- 可重复执行：菜单已存在就不动，不会清掉已经在「角色管理」里给角色勾选的授权。
-- 超级管理员（admin）不受影响；其他角色默认没有这两个权限，需要的在「系统管理 → 角色管理」里勾选。

insert into sys_menu
select 2107,'储值扣款','2101','6','','','','',1,0,'F','0','0','craft:settle:stored','#','admin',sysdate(),'',null,'结算时选「储值」从会员余额扣款'
from dual where not exists (select 1 from sys_menu where menu_id = 2107);

insert into sys_menu
select 2108,'改选套餐','2101','7','','','','',1,0,'F','0','0','craft:settle:change','#','admin',sysdate(),'',null,'结算时把系统匹配的套餐改成其他套餐'
from dual where not exists (select 1 from sys_menu where menu_id = 2108);

-- 可选：让已经有「结束台位」权限的角色保持原来的能力（照旧能用储值扣款、能改选套餐）。
-- 不执行的话，这些角色要在「角色管理」里手动勾选。需要时去掉下面两行开头的注释再执行。
-- insert ignore into sys_role_menu(role_id, menu_id) select role_id, 2107 from sys_role_menu where menu_id = 2106;
-- insert ignore into sys_role_menu(role_id, menu_id) select role_id, 2108 from sys_role_menu where menu_id = 2106;
