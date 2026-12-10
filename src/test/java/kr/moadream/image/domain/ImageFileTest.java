package kr.moadream.image.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ImageFileTest {

    private static final byte[] HEAD = {
        (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R',
        0, 0, 0, 1, 0, 0, 0, 1, 8, 6, 0, 0, 0, 1, 2, 3, 4};
    private static final byte[] IEND = {0, 0, 0, 0, 'I', 'E', 'N', 'D', (byte) 0xAE, 0x42, 0x60, (byte) 0x82};
    private static final byte[] PNG = concat(HEAD, IEND);
    private static final byte[] JPEG = {
        (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, (byte) 0xFF, (byte) 0xD9};
    private static final byte[] GIF87 = {'G', 'I', 'F', '8', '7', 'a', 1, 2, 3, 4, 5, 6, 7, 0x3B};
    private static final byte[] GIF89 = {'G', 'I', 'F', '8', '9', 'a', 1, 2, 3, 4, 5, 6, 7, 0x3B};
    private static final byte[] WEBP = webp("VP8 ", 0);
    private static final byte[] BYTES = PNG;

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] r = new byte[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    /** RIFF 크기는 전체 길이 - 8 + sizeDelta. */
    private static byte[] webp(String chunk, int sizeDelta) {
        byte[] payload = {1, 2, 3, 4, 5, 6, 7, 8};
        byte[] r = concat(new byte[] {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'},
                concat(chunk.getBytes(StandardCharsets.US_ASCII), payload));
        int size = r.length - 8 + sizeDelta;
        r[4] = (byte) size;
        r[5] = (byte) (size >> 8);
        r[6] = (byte) (size >> 16);
        r[7] = (byte) (size >> 24);
        return r;
    }

    private static byte[] cut(byte[] c, int tail) {
        return Arrays.copyOf(c, c.length - tail);
    }

    @Test
    void 허용한_형식은_시그니처와_구조가_맞으면_받는다() {
        assertThat(new ImageFile("image/jpeg", JPEG).contentType()).isEqualTo("image/jpeg");
        assertThat(new ImageFile("image/png", PNG).contentType()).isEqualTo("image/png");
        assertThat(new ImageFile("image/gif", GIF87).contentType()).isEqualTo("image/gif");
        assertThat(new ImageFile("image/gif", GIF89).contentType()).isEqualTo("image/gif");
        assertThat(new ImageFile("image/webp", WEBP).contentType()).isEqualTo("image/webp");
        assertThat(new ImageFile("image/webp", webp("VP8L", 0)).contentType()).isEqualTo("image/webp");
        assertThat(new ImageFile("image/webp", webp("VP8X", 0)).contentType()).isEqualTo("image/webp");
    }

    @Test
    void 선언한_형식과_내용이_다르면_거절한다() {
        byte[] html = "<html>error</html>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> new ImageFile("image/png", html)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ImageFile("image/jpeg", PNG)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 잘린_파일은_거절한다() {
        byte[] signatureOnly = Arrays.copyOf(PNG, 8);
        assertThatThrownBy(() -> new ImageFile("image/png", signatureOnly)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ImageFile("image/png", cut(PNG, 12))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ImageFile("image/jpeg", cut(JPEG, 2))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ImageFile("image/gif", cut(GIF89, 1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void webp는_RIFF_크기와_청크가_맞아야_한다() {
        assertThatThrownBy(() -> new ImageFile("image/webp", webp("VP8 ", 2)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ImageFile("image/webp", webp("ABCD", 0)))
                .isInstanceOf(IllegalArgumentException.class);
        byte[] shortWebp = {'R', 'I', 'F', 'F', 1, 2, 3, 4, 'W', 'E', 'B'};
        assertThatThrownBy(() -> new ImageFile("image/webp", shortWebp)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 형식을_소문자로_정규화한다() {
        assertThat(new ImageFile("image/PNG; charset=x", BYTES).contentType()).isEqualTo("image/png");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"text/html", "image/svg+xml"})
    void 받지_않는_형식은_거절한다(String type) {
        assertThatThrownBy(() -> new ImageFile(type, BYTES)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 내용이_없으면_거절한다() {
        assertThatThrownBy(() -> new ImageFile("image/png", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ImageFile("image/png", new byte[0])).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 최대_크기까지만_받는다() {
        byte[] max = sizedPng(ImageFile.MAX_BYTES);
        byte[] over = sizedPng(ImageFile.MAX_BYTES + 1);
        assertThatCode(() -> new ImageFile("image/png", max)).doesNotThrowAnyException();
        assertThatThrownBy(() -> new ImageFile("image/png", over)).isInstanceOf(IllegalArgumentException.class);
    }

    private static byte[] sizedPng(int length) {
        byte[] r = new byte[length];
        System.arraycopy(HEAD, 0, r, 0, HEAD.length);
        System.arraycopy(IEND, 0, r, length - IEND.length, IEND.length);
        return r;
    }

    @Test
    void 내용으로_형식을_정한다() {
        assertThat(ImageFile.fromContent(JPEG).contentType()).isEqualTo("image/jpeg");
        assertThat(ImageFile.fromContent(PNG).contentType()).isEqualTo("image/png");
        assertThat(ImageFile.fromContent(GIF87).contentType()).isEqualTo("image/gif");
        assertThat(ImageFile.fromContent(GIF89).contentType()).isEqualTo("image/gif");
        assertThat(ImageFile.fromContent(WEBP).contentType()).isEqualTo("image/webp");
        assertThat(ImageFile.fromContent(webp("VP8X", 0)).contentType()).isEqualTo("image/webp");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "3c703e746578743c2f703e", // <p>text</p>
        "89504e47", // png 앞부분만
        "ffd8", // jpeg 앞부분만
        "474946383861010203040506073b", // GIF88a
        "524946462400000041564920", // RIFF 지만 WEBP 가 아님
        "52494646"})
    void 형식을_정할_수_없는_내용은_거절한다(String hex) {
        byte[] content = hex == null ? null : HexFormat.of().parseHex(hex);

        assertThatThrownBy(() -> ImageFile.fromContent(content)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 내용으로_정해도_구조와_크기가_맞아야_한다() {
        assertThatThrownBy(() -> ImageFile.fromContent(cut(PNG, 12))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ImageFile.fromContent(cut(JPEG, 2))).isInstanceOf(IllegalArgumentException.class);
        assertThatCode(() -> ImageFile.fromContent(sizedPng(ImageFile.MAX_BYTES))).doesNotThrowAnyException();
        assertThatThrownBy(() -> ImageFile.fromContent(sizedPng(ImageFile.MAX_BYTES + 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void key는_내용의_해시다() {
        ImageKey key = new ImageFile("image/png", BYTES).key("products");

        assertThat(key.value()).matches("products/[0-9a-f]{64}\\.png");
        assertThat(new ImageFile("image/png", PNG.clone()).key("products")).isEqualTo(key);
        byte[] other = PNG.clone();
        other[20] = 4;
        assertThat(new ImageFile("image/png", other).key("products")).isNotEqualTo(key);
    }

    @Test
    void ImageKey는_정해진_형식만_받는다() {
        assertThat(new ImageKey("products/abc.jpg").value()).isEqualTo("products/abc.jpg");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"../a.jpg", "products/../../a.jpg", "/abs.jpg", "products/A.jpg", "a", "products//a.jpg"})
    void ImageKey는_쓸_수_없는_값을_거절한다(String value) {
        assertThatThrownBy(() -> new ImageKey(value)).isInstanceOf(IllegalArgumentException.class);
    }
}
