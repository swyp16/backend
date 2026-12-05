package kr.moadream.common.crypto;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 민감정보 암호화 키를 설정에서 읽는다. 키는 환경변수로만 넣는다.
 *
 * <ul>
 *   <li>{@code APP_CRYPTO_KEYS}: {@code v1:Base64키,v2:Base64키}. 키는 32바이트({@code openssl rand -base64 32})</li>
 *   <li>{@code APP_CRYPTO_ACTIVE_KEY_ID}: 새로 쓰는 값에 쓸 키 ID</li>
 * </ul>
 *
 * <p>키가 없거나 형식이 틀리면 앱이 뜨지 않는다. 키 교체 절차는 ADR 0026에 있다.
 */
@Configuration(proxyBeanMethods = false)
class CryptoConfig {

    @Bean
    FieldCipher fieldCipher(
            @Value("${app.crypto.keys:}") String keys,
            @Value("${app.crypto.active-key-id:}") String activeKeyId) {
        return FieldCipher.parse(keys, activeKeyId);
    }
}
