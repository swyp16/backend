package kr.moadream.auth.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LoginSessionTest {

    @ParameterizedTest
    @ValueSource(strings = {"/", "/f/ABC123", "/gift/xyz?from=link#top", "/search?q=%EA%B0%80"})
    void 프론트_화면_경로는_받는다(String path) {
        assertThat(LoginSession.isOwnPath(path)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "f/ABC123", "https://evil.example.com", "//evil.example.com", "/\\evil.example.com",
            "/a\r\nSet-Cookie: x=1", "/가", "/a b"})
    void 그_밖의_값은_받지_않는다(String path) {
        assertThat(LoginSession.isOwnPath(path)).isFalse();
    }
}
