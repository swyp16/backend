CREATE TABLE members (
    id               VARCHAR(12) PRIMARY KEY,
    provider         VARCHAR(10)  NOT NULL,
    provider_user_id VARCHAR(255),
    email            VARCHAR(320),
    name             VARCHAR(20)  NOT NULL,
    terms_agreed_at  TIMESTAMPTZ  NOT NULL,
    withdrawn_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_members_provider_user UNIQUE (provider, provider_user_id)
);

CREATE TABLE refresh_tokens (
    id         VARCHAR(12) PRIMARY KEY,
    member_id  VARCHAR(12) NOT NULL REFERENCES members (id),
    family_id  VARCHAR(12) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    rotated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_refresh_tokens_member_id ON refresh_tokens (member_id);
CREATE INDEX idx_refresh_tokens_family_id ON refresh_tokens (family_id);
