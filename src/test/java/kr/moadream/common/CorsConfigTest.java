package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.filter.CorsFilter;

class CorsConfigTest {

    private static final String ALLOWED =
            "https://front.example.com, https://front-*.preview.example.com, http://localhost:[5173,3000]";

    @Test
    void 허용한_Origin은_통과한다() {
        assertThat(preflight(ALLOWED, "https://front.example.com")).hasStatusOk()
                .headers().hasValue("Access-Control-Allow-Origin", "https://front.example.com");
    }

    @Test
    void 패턴에_맞는_Origin은_통과한다() {
        assertThat(preflight(ALLOWED, "https://front-git-main.preview.example.com")).hasStatusOk()
                .headers().hasValue("Access-Control-Allow-Origin", "https://front-git-main.preview.example.com");
    }

    @Test
    void 포트_목록_패턴도_쓸_수_있다() {
        assertThat(preflight(ALLOWED, "http://localhost:3000")).hasStatusOk();
    }

    @Test
    void 허용하지_않은_Origin은_막는다() {
        assertThat(preflight(ALLOWED, "https://other.example.com")).hasStatus(403);
    }

    @Test
    void Origin_하나만_넣어도_앞뒤_공백은_무시한다() {
        assertThat(preflight("  https://front.example.com  ", "https://front.example.com")).hasStatusOk()
                .headers().hasValue("Access-Control-Allow-Origin", "https://front.example.com");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", ",", " , "})
    void 허용_Origin을_비우면_다른_Origin은_모두_막는다(String allowedOrigins) {
        assertThat(preflight(allowedOrigins, "https://other.example.com"))
                .hasStatus(403)
                .headers().doesNotContainHeader("Access-Control-Allow-Origin");
    }

    private static MvcTestResult preflight(String allowedOrigins, String origin) {
        var cors = new CorsFilter(new CorsConfig().corsConfigurationSource(allowedOrigins));
        return MockMvcTester.of(List.of(), builder -> builder.addFilters(cors).build())
                .options().uri("/test/sample")
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "DELETE")
                .exchange();
    }
}
