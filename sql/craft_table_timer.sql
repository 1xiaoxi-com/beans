-- Optional table timer. Existing sessions remain untimed with NULL values.
alter table craft_table_session
  add column duration_minutes int default null comment 'Timer duration in minutes; NULL means all day' after open_time,
  add column planned_end_time datetime default null comment 'Planned end time; NULL means untimed' after duration_minutes;
