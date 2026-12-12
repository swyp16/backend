-- 회원별 참여코드 오입력 상태(14-52). 회원마다 한 행이다.
-- 오입력이 정책 횟수(Policy.PARTICIPATION_CODE_MAX_FAILURES)에 닿으면 locked_until 까지 입력을 막는다.
-- 맞히거나 잠금이 끝난 뒤 다시 틀리면 횟수를 처음부터 센다. 쓰는 쪽은 members 행을 잠근 뒤 읽고 쓴다.
CREATE TABLE participation_code_attempts (
    id            VARCHAR(12) PRIMARY KEY,
    member_id     VARCHAR(12) NOT NULL UNIQUE REFERENCES members (id),
    failure_count INTEGER     NOT NULL,
    locked_until  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL,
    updated_at    TIMESTAMPTZ NOT NULL
);
