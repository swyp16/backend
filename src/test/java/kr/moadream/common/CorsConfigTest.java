package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RestController;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = CorsConfigTest.SampleController.class,
        properties = "app.cors.allowed-origins=https://front.example.com, https://front-*.preview.example.com, http://localhost:[5173,3000]")
@Import(CorsConfigTest.SampleController.class)
class CorsConfigTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void 허용한_Origin은_통과한다() {
        assertThat(preflight("https://front.example.com")).hasStatusOk()
                .headers().hasValue("Access-Control-Allow-Origin", "https://front.example.com");
    }

    @Test
    void 패턴에_맞는_Origin은_통과한다() {
        assertThat(preflight("https://front-git-main.preview.example.com")).hasStatusOk()
                .headers().hasValue("Access-Control-Allow-Origin", "https://front-git-main.preview.example.com");
    }

    @Test
    void 포트_목록_패턴도_쓸_수_있다() {
        assertThat(preflight("http://localhost:3000")).hasStatusOk();
    }

    @Test
    void 허용하지_않은_Origin은_막는다() {
        assertThat(preflight("https://other.example.com")).hasStatus(403);
    }

    private MvcTestResult preflight(String origin) {
        return mvc.options().uri("/test/sample")
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "DELETE")
                .exchange();
    }

    @RestController
    static class SampleController {

        @DeleteMapping("/test/sample")
        void delete() {
        }
    }
}
