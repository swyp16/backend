-- 펀딩 취소(14-63). 취소하면 status 가 CANCELED 가 되고 취소 시각을 남긴다. 취소하지 않은 펀딩은 NULL 이다.
ALTER TABLE fundings ADD COLUMN canceled_at TIMESTAMPTZ;
