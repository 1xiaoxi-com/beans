-- ============================================================================
-- 精简若依非必要模块 — 增量数据库清理脚本（方案 A）
-- 适用范围：与精简后的 RuoYi-Vue / RuoYi-Vue3 代码同步执行
-- 清理模块：
--   1. 岗位管理（menu_id: 104 及按钮 1020-1024）
--   2. 通知公告（menu_id: 107 及按钮 1035-1038）
--   3. 在线用户（menu_id: 109 及按钮 1046-1048）
--   4. 数据监控（menu_id: 111）、服务监控（112）、缓存监控（113）、缓存列表（114）
--   5. 若依示例定时任务 ryTask（job_id: 1, 2, 3）及自助注册开关参数
-- 保留模块：
--   用户/角色/菜单/部门/字典/参数底座/操作日志/登录日志/定时任务（含 10 个 CraftTask）
-- ============================================================================

-- 1. 清理角色-菜单关联与菜单记录（按 menu_id 与权限前缀双重兜底，幂等可重复执行）
DELETE FROM sys_role_menu
WHERE menu_id IN (
    SELECT menu_id FROM (
        SELECT menu_id FROM sys_menu
        WHERE menu_id IN (
            104, 1020, 1021, 1022, 1023, 1024,
            107, 1035, 1036, 1037, 1038,
            109, 1046, 1047, 1048,
            111, 112, 113, 114
        )
        OR perms LIKE 'system:post:%'
        OR perms LIKE 'system:notice:%'
        OR perms LIKE 'monitor:online:%'
        OR perms LIKE 'monitor:druid:%'
        OR perms LIKE 'monitor:server:%'
        OR perms LIKE 'monitor:cache:%'
    ) tmp
);

DELETE FROM sys_menu
WHERE menu_id IN (
    104, 1020, 1021, 1022, 1023, 1024,
    107, 1035, 1036, 1037, 1038,
    109, 1046, 1047, 1048,
    111, 112, 113, 114
)
OR perms LIKE 'system:post:%'
OR perms LIKE 'system:notice:%'
OR perms LIKE 'monitor:online:%'
OR perms LIKE 'monitor:druid:%'
OR perms LIKE 'monitor:server:%'
OR perms LIKE 'monitor:cache:%';

-- 2. 清理已移除的 RyTask 演示定时任务（保留 CraftTask 业务任务 101-110）
DELETE FROM sys_job WHERE invoke_target LIKE 'ryTask.%';

-- 3. 清理已移除的自助注册开关参数与通知公告字典（不影响 craft_notice 小程序公告）
DELETE FROM sys_config WHERE config_key = 'sys.account.registerUser';
DELETE FROM sys_dict_data WHERE dict_type IN ('sys_notice_type', 'sys_notice_status');
DELETE FROM sys_dict_type WHERE dict_type IN ('sys_notice_type', 'sys_notice_status');

-- ============================================================================
-- 4. 可选：物理删除不再使用的旧表（默认注释，确认不再需要历史数据后手动取消注释执行）
-- ============================================================================
-- DROP TABLE IF EXISTS sys_user_post;
-- DROP TABLE IF EXISTS sys_post;
-- DROP TABLE IF EXISTS sys_notice_read;
-- DROP TABLE IF EXISTS sys_notice;
-- DROP TABLE IF EXISTS gen_table_column;
-- DROP TABLE IF EXISTS gen_table;
