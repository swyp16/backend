CREATE TABLE faqs (
    id            VARCHAR(12) PRIMARY KEY,
    created_at    TIMESTAMPTZ NOT NULL,
    updated_at    TIMESTAMPTZ NOT NULL,
    question      TEXT NOT NULL,
    answer        TEXT NOT NULL,
    display_order INTEGER NOT NULL CHECK (display_order >= 0)
);

CREATE INDEX idx_faqs_display_order_id ON faqs (display_order, id);
