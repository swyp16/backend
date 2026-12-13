-- 기간 연장(14-62). 연장할 때마다 end_date, deadline_at 을 늘리고 횟수를 센다.
ALTER TABLE fundings ADD COLUMN extension_count INTEGER NOT NULL DEFAULT 0;
