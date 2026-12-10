package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 시각·enum 쿼리·경로 파라미터 규칙(coding-rules.md "JSON 규약"). 형식 오류 응답은 입력값을 되돌려주지 않는다. */
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = InstantParamTest.EchoController.class)
@Import(InstantParamTest.EchoController.class)
class InstantParamTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void 오프셋이_있는_시각은_받는다() {
        assertThat(mvc.get().uri("/test/instant").param("at", "2026-12-20T12:00:00+09:00"))
                .hasStatusOk().bodyText().isEqualTo("2026-12-20T03:00:00Z");
        assertThat(mvc.get().uri("/test/instant/2026-12-20T03:00:00Z"))
                .hasStatusOk().bodyText().isEqualTo("2026-12-20T03:00:00Z");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1734663600000", "2026-12-20T12:00:00", "2026-12-20"})
    void 숫자나_오프셋_없는_시각은_거부한다(String at) {
        assertFixedBadRequest(mvc.get().uri("/test/instant").param("at", at).exchange(), at);
        assertFixedBadRequest(mvc.get().uri("/test/instant/" + at).exchange(), at);
    }

    @Test
    void enum_파라미터는_순서값을_거부한다() {
        assertFixedBadRequest(mvc.get().uri("/test/status").param("status", "0").exchange(), "'0'");
        assertThat(mvc.get().uri("/test/status").param("status", "WAITING")).hasStatusOk();
    }

    private static void assertFixedBadRequest(MvcTestResult result, String input) {
        assertThat(result).hasStatus(400).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(ApiExceptionHandler.BAD_REQUEST_DETAIL);
        assertThat(result).bodyText().doesNotContain(input);
    }

    enum Status { WAITING }

    @RestController
    static class EchoController {

        @GetMapping("/test/instant")
        String query(@RequestParam Instant at) {
            return at.toString();
        }

        @GetMapping("/test/status")
        String status(@RequestParam Status status) {
            return status.name();
        }

        @GetMapping("/test/instant/{at}")
        String path(@PathVariable Instant at) {
            return at.toString();
        }
    }
}
