CREATE TABLE inquiries (
    id          VARCHAR(12) PRIMARY KEY,
    member_id   VARCHAR(12)  NOT NULL REFERENCES members (id),
    category    VARCHAR(32)  NOT NULL,
    title       TEXT         NOT NULL,
    content     TEXT         NOT NULL,
    answer      TEXT,
    answered_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT inquiries_answer_pair CHECK ((answer IS NULL) = (answered_at IS NULL))
);

CREATE INDEX idx_inquiries_member_created_id ON inquiries (member_id, created_at DESC, id DESC);
