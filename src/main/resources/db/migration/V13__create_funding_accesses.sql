CREATE TABLE funding_accesses (
    id          VARCHAR(12) PRIMARY KEY,
    member_id   VARCHAR(12) NOT NULL REFERENCES members (id),
    funding_id  VARCHAR(12) NOT NULL REFERENCES fundings (id),
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_funding_accesses_member_funding UNIQUE (member_id, funding_id)
);

CREATE INDEX idx_funding_accesses_funding_id ON funding_accesses (funding_id);
