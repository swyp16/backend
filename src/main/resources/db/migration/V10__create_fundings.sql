CREATE TABLE fundings (
    id                      VARCHAR(12) PRIMARY KEY,
    owner_id                VARCHAR(12) NOT NULL REFERENCES members (id),
    lookup_id               VARCHAR(12) NOT NULL REFERENCES account_holder_lookups (id),
    request_fingerprint     VARCHAR(64) NOT NULL,
    type                    VARCHAR(20) NOT NULL,
    status                  VARCHAR(30) NOT NULL,
    recipient_name          TEXT NOT NULL,
    goal_amount             BIGINT NOT NULL,
    end_date                DATE NOT NULL,
    deadline_at             TIMESTAMPTZ NOT NULL,
    bank_code               VARCHAR(3) NOT NULL,
    account_number          VARCHAR(255) NOT NULL,
    holder_name             VARCHAR(255) NOT NULL,
    participation_code      VARCHAR(6) NOT NULL,
    gift_token              VARCHAR(36) NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL,
    updated_at              TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_fundings_lookup_id UNIQUE (lookup_id),
    CONSTRAINT uq_fundings_participation_code UNIQUE (participation_code),
    CONSTRAINT uq_fundings_gift_token UNIQUE (gift_token)
);

CREATE INDEX idx_fundings_owner_id ON fundings (owner_id);

CREATE TABLE funding_items (
    id          VARCHAR(12) PRIMARY KEY,
    funding_id  VARCHAR(12) NOT NULL REFERENCES fundings (id),
    position    INTEGER NOT NULL,
    name        VARCHAR(100) NOT NULL,
    price       BIGINT NOT NULL,
    store_name  VARCHAR(50),
    url         VARCHAR(2048),
    image_key   VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_funding_items_position UNIQUE (funding_id, position)
);
