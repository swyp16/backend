CREATE TABLE funding_participations (
    id              VARCHAR(12) PRIMARY KEY,
    funding_id      VARCHAR(12) NOT NULL REFERENCES fundings (id),
    member_id       VARCHAR(12) NOT NULL REFERENCES members (id),
    notified_amount BIGINT NOT NULL,
    notified_at     TIMESTAMPTZ,
    deposit_status  VARCHAR(30) NOT NULL,
    message         TEXT,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_funding_participations_funding_member UNIQUE (funding_id, member_id),
    CONSTRAINT ck_funding_participations_notice CHECK (
        (deposit_status = 'MESSAGE_ONLY' AND notified_amount = 0 AND notified_at IS NULL)
        OR (deposit_status IN ('PENDING', 'CONFIRMED', 'UNPAID') AND notified_amount > 0 AND notified_at IS NOT NULL)
    )
);
