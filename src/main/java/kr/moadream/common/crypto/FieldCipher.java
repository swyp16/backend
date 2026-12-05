package kr.moadream.common.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 계좌번호·예금주 같은 민감정보를 컬럼 값 단위로 암호화한다. AES-256-GCM이고 값마다 새 IV를 쓴다.
 *
 * <p>저장 형식은 {@code {키 ID}:{Base64(IV 12바이트 ‖ 암호문 ‖ 태그 16바이트)}}다. 키 ID를 함께 저장하므로 키를 바꾼 뒤에도
 * 예전 키로 쓴 값을 읽을 수 있다. 새로 쓰는 값은 항상 활성 키로 암호화한다. 같은 평문도 매번 암호문이 달라서 이 컬럼으로는
 * 검색하거나 unique 제약을 걸 수 없다.
 *
 * <p>오류 메시지에는 평문과 암호문을 넣지 않는다.
 */
public final class FieldCipher {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private static final int KEY_LENGTH = 32;
    private static final Pattern KEY_ID = Pattern.compile("[A-Za-z0-9]{1,8}");

    private final Map<String, SecretKey> keys;
    private final String activeKeyId;
    private final SecureRandom random = new SecureRandom();

    /**
     * @param keys        키 ID → 32바이트 키
     * @param activeKeyId 새로 쓰는 값에 쓸 키 ID. {@code keys}에 있어야 한다
     */
    public FieldCipher(Map<String, byte[]> keys, String activeKeyId) {
        if (keys.isEmpty()) {
            throw new IllegalArgumentException("암호화 키가 없습니다.");
        }
        Map<String, SecretKey> parsed = new LinkedHashMap<>();
        keys.forEach((id, key) -> {
            if (!KEY_ID.matcher(id).matches()) {
                throw new IllegalArgumentException("암호화 키 ID는 영문과 숫자 1~8자입니다.");
            }
            if (key.length != KEY_LENGTH) {
                throw new IllegalArgumentException("암호화 키는 32바이트(AES-256)여야 합니다. 키 ID: " + id);
            }
            parsed.put(id, new SecretKeySpec(key, "AES"));
        });
        if (!parsed.containsKey(activeKeyId)) {
            throw new IllegalArgumentException("활성 키 ID가 키 목록에 없습니다: " + activeKeyId);
        }
        this.keys = Map.copyOf(parsed);
        this.activeKeyId = activeKeyId;
    }

    /**
     * {@code v1:Base64키,v2:Base64키} 형식의 문자열에서 만든다. 환경변수로 키를 넣을 때 쓴다.
     */
    public static FieldCipher parse(String keys, String activeKeyId) {
        if (keys == null || keys.isBlank()) {
            throw new IllegalArgumentException("암호화 키가 없습니다.");
        }
        Map<String, byte[]> parsed = new LinkedHashMap<>();
        for (String entry : keys.split(",")) {
            String[] idAndKey = entry.strip().split(":", 2);
            if (idAndKey.length != 2) {
                throw new IllegalArgumentException("암호화 키는 {키 ID}:{Base64 키} 형식이어야 합니다.");
            }
            byte[] key;
            try {
                key = Base64.getDecoder().decode(idAndKey[1].strip());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("암호화 키가 Base64가 아닙니다.");
            }
            if (parsed.put(idAndKey[0].strip(), key) != null) {
                throw new IllegalArgumentException("암호화 키 ID가 겹칩니다.");
            }
        }
        return new FieldCipher(parsed, activeKeyId == null ? "" : activeKeyId.strip());
    }

    public String encrypt(String plaintext) {
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keys.get(activeKeyId), new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] payload = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
            return activeKeyId + ":" + Base64.getEncoder().encodeToString(payload);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("값을 암호화하지 못했습니다.", e);
        }
    }

    public String decrypt(String stored) {
        int separator = stored.indexOf(':');
        String keyId = separator < 0 ? "" : stored.substring(0, separator);
        SecretKey key = keys.get(keyId);
        if (key == null) {
            throw new IllegalStateException("암호문의 키 ID를 모릅니다: " + (KEY_ID.matcher(keyId).matches() ? keyId : "?"));
        }
        try {
            byte[] payload = Base64.getDecoder().decode(stored.substring(separator + 1));
            if (payload.length < IV_LENGTH + TAG_BITS / 8) {
                throw new IllegalStateException("암호문이 너무 짧습니다. 키 ID: " + keyId);
            }
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, payload, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(payload, IV_LENGTH, payload.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            // 변조됐거나 키가 다르다. 원인 예외에도 값은 없다.
            throw new IllegalStateException("암호문을 풀지 못했습니다. 키 ID: " + keyId, e);
        }
    }

    /**
     * 활성 키가 아닌 키로 암호화된 값이면 true다. 키를 바꾼 뒤 다시 암호화할 값을 고를 때 쓴다.
     */
    public boolean needsReEncryption(String stored) {
        return !stored.startsWith(activeKeyId + ":");
    }
}
