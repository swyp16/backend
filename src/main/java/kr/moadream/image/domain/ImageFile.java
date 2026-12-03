package kr.moadream.image.domain;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * 저장할 이미지. 형식은 jpeg·png·webp·gif, 크기는 1바이트~5MB 다.
 * 선언한 형식과 내용의 파일 시그니처(매직 바이트)와 끝 표식 같은 최소 구조가 맞아야 한다.
 */
public record ImageFile(String contentType, byte[] content) {

    public static final int MAX_BYTES = 5 * 1024 * 1024;

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp", "image/gif", "gif");

    private static final Map<String, Predicate<byte[]>> SIGNATURES = Map.of(
            "image/jpeg", c -> startsWith(c, 0, 0xFF, 0xD8, 0xFF) && endsWith(c, 0xFF, 0xD9),
            "image/png", c -> c.length >= 45
                    && startsWith(c, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)
                    && startsWith(c, 12, 'I', 'H', 'D', 'R')
                    && endsWith(c, 0, 0, 0, 0, 'I', 'E', 'N', 'D', 0xAE, 0x42, 0x60, 0x82),
            "image/gif", c -> c.length >= 14
                    && (startsWith(c, 0, 'G', 'I', 'F', '8', '7', 'a') || startsWith(c, 0, 'G', 'I', 'F', '8', '9', 'a'))
                    && endsWith(c, 0x3B),
            "image/webp", c -> startsWith(c, 0, 'R', 'I', 'F', 'F') && startsWith(c, 8, 'W', 'E', 'B', 'P')
                    && validRiffSize(c)
                    && (startsWith(c, 12, 'V', 'P', '8', ' ') || startsWith(c, 12, 'V', 'P', '8', 'L')
                            || startsWith(c, 12, 'V', 'P', '8', 'X')));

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

    /** 내용의 파일 시그니처와 최소 구조로 형식을 정해 만든다. 맞는 형식이 없거나 크기가 맞지 않으면 {@link IllegalArgumentException}이다. */
    public static ImageFile fromContent(byte[] content) {
        String contentType = content == null ? "" : SIGNATURES.entrySet().stream()
                .filter(signature -> signature.getValue().test(content))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("");
        return new ImageFile(contentType, content);
    }

    private static boolean startsWith(byte[] content, int offset, int... expected) {
        if (offset < 0 || content.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((content[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean endsWith(byte[] content, int... expected) {
        return startsWith(content, content.length - expected.length, expected);
    }

    /** RIFF 크기(4~7바이트, 리틀 엔디언) + 8 이 전체 길이와 같다. 크기가 홀수면 패딩 1바이트를 허용한다. */
    private static boolean validRiffSize(byte[] c) {
        if (c.length < 16) {
            return false;
        }
        long size = (c[4] & 0xFFL) | (c[5] & 0xFFL) << 8 | (c[6] & 0xFFL) << 16 | (c[7] & 0xFFL) << 24;
        return size + 8 == c.length || (size % 2 == 1 && size + 9 == c.length);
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
