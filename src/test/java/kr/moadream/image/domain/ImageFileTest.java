package kr.moadream.image.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ImageFileTest {

    private static final byte[] BYTES = {1, 2, 3};

    @ParameterizedTest
    @ValueSource(strings = {"image/jpeg", "image/png", "image/webp", "image/gif"})
    void 허용한_형식은_받는다(String type) {
        assertThat(new ImageFile(type, BYTES).contentType()).isEqualTo(type);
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
        assertThatCode(() -> new ImageFile("image/png", new byte[ImageFile.MAX_BYTES])).doesNotThrowAnyException();
        assertThatThrownBy(() -> new ImageFile("image/png", new byte[ImageFile.MAX_BYTES + 1]))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void key는_내용의_해시다() {
        ImageKey key = new ImageFile("image/png", BYTES).key("products");

        assertThat(key.value()).matches("products/[0-9a-f]{64}\\.png");
        assertThat(new ImageFile("image/png", new byte[] {1, 2, 3}).key("products")).isEqualTo(key);
        assertThat(new ImageFile("image/png", new byte[] {1, 2, 4}).key("products")).isNotEqualTo(key);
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
