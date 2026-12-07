-- 예금주 조회 기록. 하루 조회 횟수를 세고, 펀딩을 열 때 확인된 기록에서 계좌와 예금주를 가져온다.
-- result 는 VERIFIED 또는 NOT_FOUND 다. NOT_FOUND 는 계좌번호와 예금주가 없다.
-- account_number, holder_name 은 암호문이다(ADR 0026).
CREATE TABLE account_holder_lookups (
    id             VARCHAR(12) PRIMARY KEY,
    member_id      VARCHAR(12) NOT NULL REFERENCES members (id),
    result         VARCHAR(20) NOT NULL,
    bank_code      VARCHAR(3)  NOT NULL,
    account_number VARCHAR(255),
    holder_name    VARCHAR(255),
    used_at        TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_account_holder_lookups_member_id_created_at ON account_holder_lookups (member_id, created_at);
