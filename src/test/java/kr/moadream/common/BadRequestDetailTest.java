package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Spring 이 만든 400 은 detail 이 하나로 고정이고 입력값을 되돌려주지 않는다. 비즈니스 오류는 자기 detail 을 둔다. */
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = BadRequestDetailTest.SampleController.class)
@Import(BadRequestDetailTest.SampleController.class)
class BadRequestDetailTest {

    @Autowired
    MockMvcTester mvc;

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"name\": \"secret-1\"", // 깨진 JSON
        "{\"name\": \"abc\", \"status\": 0}", // enum 순서값
        "{\"name\": \"abc\", \"at\": \"secret-1\"}", // 시각 형식
        "{\"name\": \"secret-1\"}" // @Valid 검증 실패
    })
    void 본문_오류는_고정_detail이다(String body) {
        assertFixed(mvc.post().uri("/test/body").contentType(MediaType.APPLICATION_JSON).content(body).exchange());
    }

    @Test
    void 파라미터_오류는_고정_detail이다() {
        assertFixed(mvc.get().uri("/test/param").param("at", "secret-1").exchange());
        assertFixed(mvc.get().uri("/test/param").exchange()); // 필수 파라미터 없음
    }

    @Test
    void 비즈니스_400은_자기_detail을_둔다() {
        assertThat(mvc.get().uri("/test/business"))
                .hasStatus(400).bodyJson().extractingPath("$.detail").isEqualTo("마감일이 지났습니다.");
    }

    private static void assertFixed(MvcTestResult result) {
        assertThat(result).hasStatus(400)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.detail").isEqualTo(ApiExceptionHandler.BAD_REQUEST_DETAIL);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        assertThat(result).bodyText().doesNotContain("secret");
    }

    enum Status { WAITING }

    record SampleRequest(@Pattern(regexp = "[a-z]+") String name, Status status, Instant at) {
    }

    @RestController
    static class SampleController {

        @PostMapping("/test/body")
        void body(@Valid @RequestBody SampleRequest request) {
        }

        @GetMapping("/test/param")
        void param(@RequestParam Instant at) {
        }

        @GetMapping("/test/business")
        void business() {
            ErrorResponseException e = new ErrorResponseException(HttpStatus.BAD_REQUEST);
            e.getBody().setDetail("마감일이 지났습니다.");
            e.getBody().setProperty("code", "FUNDING_CLOSED");
            throw e;
        }
    }
}
