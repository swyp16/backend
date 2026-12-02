package kr.moadream.image.domain;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

/**
 * 저장할 이미지. 형식은 jpeg·png·webp·gif, 크기는 1바이트~5MB 다.
 */
public record ImageFile(String contentType, byte[] content) {

    public static final int MAX_BYTES = 5 * 1024 * 1024;

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp", "image/gif", "gif");

    public ImageFile {
        contentType = contentType == null ? "" : contentType.split(";")[0].strip().toLowerCase(Locale.ROOT);
        if (!EXTENSIONS.containsKey(contentType)) {
            throw new IllegalArgumentException("받지 않는 이미지 형식이다: " + contentType);
        }
        if (content == null || content.length == 0 || content.length > MAX_BYTES) {
            throw new IllegalArgumentException("이미지는 1바이트~5MB 다");
        }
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
