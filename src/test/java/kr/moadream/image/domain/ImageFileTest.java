package kr.moadream.image.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ImageFileTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2};
    private static final byte[] GIF87 = {'G', 'I', 'F', '8', '7', 'a', 1, 2};
    private static final byte[] GIF89 = {'G', 'I', 'F', '8', '9', 'a', 1, 2};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 1, 2, 3, 4, 'W', 'E', 'B', 'P', 5};
    private static final byte[] BYTES = PNG;

    @Test
    void 허용한_형식은_시그니처가_맞으면_받는다() {
        assertThat(new ImageFile("image/jpeg", JPEG).contentType()).isEqualTo("image/jpeg");
        assertThat(new ImageFile("image/png", PNG).contentType()).isEqualTo("image/png");
        assertThat(new ImageFile("image/gif", GIF87).contentType()).isEqualTo("image/gif");
        assertThat(new ImageFile("image/gif", GIF89).contentType()).isEqualTo("image/gif");
        assertThat(new ImageFile("image/webp", WEBP).contentType()).isEqualTo("image/webp");
    }

    @Test
    void 선언한_형식과_내용이_다르면_거절한다() {
        byte[] html = "<html>error</html>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> new ImageFile("image/png", html)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ImageFile("image/jpeg", PNG)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void webp는_12바이트_미만이면_거절한다() {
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
        byte[] max = new byte[ImageFile.MAX_BYTES];
        System.arraycopy(PNG, 0, max, 0, PNG.length);
        byte[] over = new byte[ImageFile.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, over, 0, PNG.length);
        assertThatCode(() -> new ImageFile("image/png", max)).doesNotThrowAnyException();
        assertThatThrownBy(() -> new ImageFile("image/png", over)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void key는_내용의_해시다() {
        ImageKey key = new ImageFile("image/png", BYTES).key("products");

        assertThat(key.value()).matches("products/[0-9a-f]{64}\\.png");
        assertThat(new ImageFile("image/png", PNG.clone()).key("products")).isEqualTo(key);
        byte[] other = PNG.clone();
        other[other.length - 1] = 4;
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
