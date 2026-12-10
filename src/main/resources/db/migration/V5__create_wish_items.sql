CREATE TABLE wish_items (
    id         VARCHAR(12) PRIMARY KEY,
    member_id  VARCHAR(12)   NOT NULL REFERENCES members (id),
    name       VARCHAR(100)  NOT NULL,
    price      BIGINT        NOT NULL,
    store_name VARCHAR(50),
    url        VARCHAR(2048),
    image_key  VARCHAR(255),
    created_at TIMESTAMPTZ   NOT NULL,
    updated_at TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_wish_items_member_id_created_at ON wish_items (member_id, created_at DESC);
