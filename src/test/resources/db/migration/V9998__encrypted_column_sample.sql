-- 테스트 전용 테이블. EncryptedStringConverter 가 암호문을 저장하는지 확인한다(EncryptedStringConverterTest).
CREATE TABLE encrypted_column_sample (
    id             VARCHAR(12) PRIMARY KEY,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL,
    account_number VARCHAR(255)
);
