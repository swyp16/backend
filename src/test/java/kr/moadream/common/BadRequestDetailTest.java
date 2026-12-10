package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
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
        assertFixed(mvc.get().uri("/test/size").param("q", "secret-1").exchange()); // @RequestParam 검증 실패
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void 퍼센트_인코딩이_깨진_파라미터는_고정_detail이고_값을_로그에_남기지_않는다(CapturedOutput output) {
        assertFixed(mvc.get().uri("/test/encoding").exchange());
        assertFixed(mvc.get().uri("/test/encoding").param("code", "999").exchange()); // 알 수 없는 상태
        assertFixed(mvc.get().uri("/test/encoding").param("code", "200").exchange()); // 오류가 아닌 상태
        assertThat(output).doesNotContain("secret");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void Tomcat이_붙인_400이_아닌_상태는_그대로_내리고_값을_로그에_남기지_않는다(CapturedOutput output) {
        MvcTestResult result = mvc.get().uri("/test/encoding").param("code", "413").exchange();

        assertThat(result).hasStatus(413).bodyJson().extractingPath("$.code").isEqualTo("CONTENT_TOO_LARGE");
        assertThat(result).bodyJson().doesNotHavePath("$.detail");
        assertThat(result).bodyText().doesNotContain("secret");
        assertThat(output).doesNotContain("secret");
    }

    @Test
    void 사백이_아닌_Spring_오류는_detail을_그대로_둔다() {
        assertThat(mvc.post().uri("/test/param"))
                .hasStatus(405).bodyJson().extractingPath("$.detail").isEqualTo("Method 'POST' is not supported.");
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
            throw new FundingClosedException();
        }

        @GetMapping("/test/size")
        void size(@RequestParam @Size(max = 3) String q) {
        }

        // 실제 요청에서는 Tomcat 이 ?q=%FF 같은 파라미터를 읽을 때 던진다. 메시지에 입력값이 들어 있다.
        // 파라미터가 너무 많거나 크면 413 같은 상태를 붙인다.
        @GetMapping("/test/encoding")
        void encoding(@RequestParam(defaultValue = "400") int code) {
            throw new InvalidParameterException("Character decoding failed. Parameter [q] with value [secret-1]", code);
        }
    }

    static class FundingClosedException extends ErrorResponseException {

        FundingClosedException() {
            super(HttpStatus.BAD_REQUEST);
            getBody().setDetail("마감일이 지났습니다.");
            getBody().setProperty("code", "FUNDING_CLOSED");
        }
    }
}
