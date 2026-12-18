UPDATE sys_menu SET parent_id = 2100, order_num = 2 WHERE menu_id = 2001;
DELETE FROM sys_role_menu WHERE menu_id = 2000;
DELETE FROM sys_menu WHERE menu_id = 2000;
