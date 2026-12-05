package kr.moadream.common.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class FieldCipherTest {

    private static final String KEY_1 = "yXQN6b9APguuqclO+OusE6tTTH3rd1FG7ZMclBnTjxQ=";
    private static final String KEY_2 = "mTUSDOVB5JtKcEPdXDglyBcUquXWPyRB27Ytb0waF9Q=";
    private static final String ACCOUNT = "110123456789";

    private final FieldCipher cipher = FieldCipher.parse("v1:" + KEY_1, "v1");

    @Test
    void 암호화한_값을_풀면_원문이다() {
        String stored = cipher.encrypt(ACCOUNT);

        assertThat(stored).startsWith("v1:").doesNotContain(ACCOUNT);
        assertThat(cipher.decrypt(stored)).isEqualTo(ACCOUNT);
        assertThat(cipher.decrypt(cipher.encrypt("홍길동"))).isEqualTo("홍길동");
    }

    @Test
    void 같은_값도_매번_암호문이_다르다() {
        assertThat(cipher.encrypt(ACCOUNT)).isNotEqualTo(cipher.encrypt(ACCOUNT));
    }

    @Test
    void 키를_바꾼_뒤에도_예전_키로_쓴_값을_읽고_새_값은_새_키로_쓴다() {
        String old = cipher.encrypt(ACCOUNT);
        FieldCipher rotated = FieldCipher.parse("v1:" + KEY_1 + ", v2:" + KEY_2, "v2");

        String fresh = rotated.encrypt(ACCOUNT);

        assertThat(rotated.decrypt(old)).isEqualTo(ACCOUNT);
        assertThat(fresh).startsWith("v2:");
        assertThat(rotated.needsReEncryption(old)).isTrue();
        assertThat(rotated.needsReEncryption(fresh)).isFalse();
    }

    @Test
    void 키_목록에서_빠진_키로_쓴_값은_풀지_못한다() {
        String old = cipher.encrypt(ACCOUNT);
        FieldCipher withoutV1 = FieldCipher.parse("v2:" + KEY_2, "v2");

        assertThatThrownBy(() -> withoutV1.decrypt(old))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("v1");
    }

    @Test
    void 변조된_암호문은_풀지_못하고_오류에_값이_없다() {
        String stored = cipher.encrypt(ACCOUNT);
        byte[] payload = Base64.getDecoder().decode(stored.substring(3));
        payload[payload.length - 1] ^= 1;
        String tampered = "v1:" + Base64.getEncoder().encodeToString(payload);

        assertThatThrownBy(() -> cipher.decrypt(tampered))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(ACCOUNT)
                .hasMessageNotContaining(tampered);
    }

    @Test
    void 형식이_틀린_암호문은_풀지_못한다() {
        assertThatThrownBy(() -> cipher.decrypt("v1:not-base64!")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cipher.decrypt("v1:AAAA")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cipher.decrypt(ACCOUNT)).isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(ACCOUNT);
    }

    @Test
    void 키_설정이_틀리면_만들지_못한다() {
        assertThatThrownBy(() -> FieldCipher.parse("", "v1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FieldCipher.parse("v1:" + KEY_1, "")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FieldCipher.parse("v1:" + KEY_1, "v2")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FieldCipher.parse("v1:" + KEY_1 + ",v1:" + KEY_2, "v1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FieldCipher.parse("v1:c2hvcnQ=", "v1")) // 5바이트
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageNotContaining("c2hvcnQ=");
        assertThatThrownBy(() -> FieldCipher.parse("v1:###", "v1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FieldCipher.parse(KEY_1, "v1")).isInstanceOf(IllegalArgumentException.class);
    }
}
