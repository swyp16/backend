package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RestController;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = CorsConfigEmptyTest.SampleController.class, properties = "app.cors.allowed-origins=")
@Import(CorsConfigEmptyTest.SampleController.class)
class CorsConfigEmptyTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void 허용_Origin을_비우면_다른_Origin은_모두_막는다() {
        assertThat(mvc.options().uri("/test/sample")
                .header("Origin", "https://other.example.com")
                .header("Access-Control-Request-Method", "DELETE")
                .exchange())
                .hasStatus(403)
                .headers().doesNotContainHeader("Access-Control-Allow-Origin");
    }

    @RestController
    static class SampleController {

        @DeleteMapping("/test/sample")
        void delete() {
        }
    }
}
