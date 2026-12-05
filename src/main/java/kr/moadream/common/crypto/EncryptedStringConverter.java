package kr.moadream.common.crypto;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * 민감정보 컬럼을 {@link FieldCipher}로 암호화해 저장한다. 엔티티 필드에 붙인다.
 *
 * <pre>{@code
 * @Convert(converter = EncryptedStringConverter.class)
 * @Column(name = "account_number")
 * private String accountNumber;
 * }</pre>
 *
 * <p>컬럼은 {@code VARCHAR(255)}로 만든다. 평문 UTF-8 150바이트(한글 50자)까지 들어간다. Hibernate가 Spring 빈으로 만들어서
 * 생성자로 {@link FieldCipher}를 받는다.
 */
@Converter
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    private final FieldCipher cipher;

    public EncryptedStringConverter(FieldCipher cipher) {
        this.cipher = cipher;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return attribute == null ? null : cipher.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        return dbData == null ? null : cipher.decrypt(dbData);
    }
}
