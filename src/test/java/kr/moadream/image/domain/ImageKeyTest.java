package kr.moadream.image.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ImageKeyTest {

    @ParameterizedTest
    @ValueSource(strings = {"products/a.jpg", "a.b", "products/sub-dir/0f.webp"})
    void 소문자_숫자_하이픈_경로를_받는다(String key) {
        assertThat(new ImageKey(key).value()).isEqualTo(key);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "products//a.jpg", "Products/a.jpg", "a/.jpg", "../a.jpg", "products/a"})
    void 형식이_다르면_거절한다(String key) {
        assertThatThrownBy(() -> new ImageKey(key)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 경로가_아주_길어도_판정한다() {
        String key = "a/".repeat(100_000) + "a.jpg";

        assertThat(new ImageKey(key).value()).isEqualTo(key);
        assertThat(key.matches(ImageKey.REGEX)).isTrue();
    }
}
