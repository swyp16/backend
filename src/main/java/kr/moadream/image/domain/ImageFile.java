package kr.moadream.image.domain;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * 저장할 이미지. 형식은 jpeg·png·webp·gif, 크기는 1바이트~5MB 다.
 * 선언한 형식과 내용의 파일 시그니처(매직 바이트)가 같아야 한다.
 */
public record ImageFile(String contentType, byte[] content) {

    public static final int MAX_BYTES = 5 * 1024 * 1024;

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp", "image/gif", "gif");

    private static final Map<String, Predicate<byte[]>> SIGNATURES = Map.of(
            "image/jpeg", c -> startsWith(c, 0, 0xFF, 0xD8, 0xFF),
            "image/png", c -> startsWith(c, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A),
            "image/gif", c -> startsWith(c, 0, 'G', 'I', 'F', '8', '7', 'a')
                    || startsWith(c, 0, 'G', 'I', 'F', '8', '9', 'a'),
            "image/webp", c -> startsWith(c, 0, 'R', 'I', 'F', 'F') && startsWith(c, 8, 'W', 'E', 'B', 'P'));

    public ImageFile {
        contentType = contentType == null ? "" : contentType.split(";")[0].strip().toLowerCase(Locale.ROOT);
        if (!EXTENSIONS.containsKey(contentType)) {
            throw new IllegalArgumentException("받지 않는 이미지 형식이다: " + contentType);
        }
        if (content == null || content.length == 0 || content.length > MAX_BYTES) {
            throw new IllegalArgumentException("이미지는 1바이트~5MB 다");
        }
        if (!SIGNATURES.get(contentType).test(content)) {
            throw new IllegalArgumentException("선언한 형식과 내용이 다르다: " + contentType);
        }
    }

    private static boolean startsWith(byte[] content, int offset, int... expected) {
        if (content.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((content[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    /** {@code {folder}/{내용의 SHA-256}.{확장자}}. 내용이 같으면 key 도 같고, 같은 key 의 내용은 바뀌지 않는다. */
    public ImageKey key(String folder) {
        try {
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
            return new ImageKey(folder + "/" + hash + "." + EXTENSIONS.get(contentType));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
