CREATE TABLE terms (
    id             VARCHAR(12) PRIMARY KEY,
    type           VARCHAR(30) NOT NULL,
    version        INTEGER     NOT NULL CHECK (version > 0),
    content        TEXT        NOT NULL,
    effective_date DATE        NOT NULL,
    active         BOOLEAN     NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_terms_type_version UNIQUE (type, version)
);

CREATE UNIQUE INDEX uk_terms_active_type ON terms (type) WHERE active;

CREATE TABLE member_terms_agreements (
    id         VARCHAR(12) PRIMARY KEY,
    member_id  VARCHAR(12) NOT NULL REFERENCES members (id),
    terms_id   VARCHAR(12) NOT NULL REFERENCES terms (id),
    agreed_at  TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_member_terms_agreements UNIQUE (member_id, terms_id)
);
