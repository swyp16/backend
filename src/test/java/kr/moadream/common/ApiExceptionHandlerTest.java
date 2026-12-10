package kr.moadream.common;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import kr.moadream.common.paging.PageQuery;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanInstantiationException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.HandlerExceptionResolver;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = ApiExceptionHandlerTest.ThrowingController.class)
@Import(ApiExceptionHandlerTest.ThrowingController.class)
class ApiExceptionHandlerTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    HandlerExceptionResolver handlerExceptionResolver;

    @Test
    void 비즈니스_오류는_직접_넣은_code를_내린다() {
        assertProblem(mvc.get().uri("/test/business").exchange(), 409, "FUNDING_CLOSED");
    }

    @Test
    void 처리하지_못한_예외는_500_ProblemDetail로_내린다() {
        assertProblem(mvc.get().uri("/test/unexpected").exchange(), 500, "INTERNAL_SERVER_ERROR");
    }

    @Test
    void 읽지_못한_multipart는_400이다() {
        MvcTestResult result = mvc.get().uri("/test/multipart").exchange();

        assertProblem(result, 400, "BAD_REQUEST");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(ApiExceptionHandler.BAD_REQUEST_DETAIL);
    }

    @Test
    void multipart_한도_초과는_413이다() {
        assertProblem(mvc.get().uri("/test/too-large").exchange(), 413, "CONTENT_TOO_LARGE");
    }

    @Test
    void 없는_경로도_ProblemDetail로_내린다() {
        assertProblem(mvc.get().uri("/test/none").exchange(), 404, "NOT_FOUND");
    }

    @Test
    void 바인딩이_아닌_곳의_생성자_거절은_500이다() {
        assertProblem(mvc.get().uri("/test/instantiate").exchange(), 500, "INTERNAL_SERVER_ERROR");
    }

    @Test
    void 핸들러가_정해지기_전의_생성자_거절도_500_ProblemDetail이다() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        BeanInstantiationException ex = new BeanInstantiationException(
                PageQuery.class, "거절", new IllegalArgumentException("거절"));

        assertThat(handlerExceptionResolver.resolveException(
                new MockHttpServletRequest("GET", "/test/items"), response, null, ex)).isNotNull();
        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(response.getContentAsString()).contains("\"code\":\"INTERNAL_SERVER_ERROR\"");
    }

    @Test
    void 다른_회원의_리소스는_없는_ID와_같은_404를_내린다() throws Exception {
        assertThat(mvc.get().uri("/test/owned/r1").param("memberId", "alice").exchange()).hasStatusOk();

        MvcTestResult others = mvc.get().uri("/test/owned/r1").param("memberId", "bob").exchange();
        MvcTestResult missing = mvc.get().uri("/test/owned/r2").param("memberId", "bob").exchange();

        assertProblem(missing, 404, "NOT_FOUND");
        assertThat(others.getResponse().getStatus()).isEqualTo(missing.getResponse().getStatus());
        assertThat(others.getResponse().getContentType()).isEqualTo(missing.getResponse().getContentType());
        assertThat(others).bodyText().isEqualTo(missing.getResponse().getContentAsString());
    }

    // 민감정보(14-44): 검증 실패나 읽지 못한 요청의 오류 응답에 입력값을 되돌려주지 않는다.
    @Test
    void 검증_실패_응답에_입력값이_없다() {
        MvcTestResult result = mvc.post().uri("/test/account").contentType(MediaType.APPLICATION_JSON)
                .content("{\"accountNumber\": \"110-1234-56789X\"}").exchange();

        assertProblem(result, 400, "BAD_REQUEST");
        assertThat(result).bodyText().doesNotContain("1234");
    }

    @Test
    void 읽지_못한_요청_응답에_입력값이_없다() {
        MvcTestResult result = mvc.post().uri("/test/account").contentType(MediaType.APPLICATION_JSON)
                .content("{\"accountNumber\": [\"110123456789\"]}").exchange();

        assertProblem(result, 400, "BAD_REQUEST");
        assertThat(result).bodyText().doesNotContain("1234");
    }

    private static void assertProblem(MvcTestResult result, int status, String code) {
        assertThat(result).hasStatus(status)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.code").isEqualTo(code);
    }

    @RestController
    static class ThrowingController {

        private static final Map<String, String> OWNERS = Map.of("r1", "alice");

        @GetMapping("/test/business")
        void business() {
            ErrorResponseException e = new ErrorResponseException(HttpStatus.CONFLICT);
            e.getBody().setProperty("code", "FUNDING_CLOSED");
            throw e;
        }

        @GetMapping("/test/owned/{id}")
        String owned(@PathVariable String id, @RequestParam String memberId) {
            if (!memberId.equals(OWNERS.get(id))) {
                throw new NotFoundException();
            }
            return id;
        }

        @PostMapping("/test/account")
        void account(@Valid @RequestBody AccountRequest request) {
        }

        @GetMapping("/test/instantiate")
        void instantiate() {
            BeanUtils.instantiateClass(Rejecting.class);
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("boom");
        }

        @GetMapping("/test/multipart")
        void multipart() {
            throw new MultipartException("boundary 없음");
        }

        @GetMapping("/test/too-large")
        void tooLarge() {
            throw new MaxUploadSizeExceededException(5 * 1024 * 1024);
        }
    }

    static class Rejecting {

        Rejecting() {
            throw new IllegalArgumentException("거절");
        }
    }

    record AccountRequest(@Pattern(regexp = "[0-9]{10,14}") String accountNumber) {
    }
}
