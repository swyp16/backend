package kr.moadream.funding.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FundingCongratsControllerTest {

    private static final String BASE = "/v1/fundings/gift/{giftToken}/messages";

    @Autowired
    MockMvcTester mvc;

    @Test
    void 축하_메시지가_들어오기_전까지_요약과_목록은_로그인하지_않아도_404다() {
        assertThat(mvc.get().uri(BASE + "/summary", "mock-gift-token-001"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().isLenientlyEqualTo("""
                        {"status":404,"detail":"리소스를 찾을 수 없습니다.","code":"NOT_FOUND"}""");
        assertThat(mvc.get().uri(BASE, "mock-gift-token-001"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    void 읽음_저장은_로그인하지_않으면_401이다() {
        assertThat(mvc.put().uri(BASE + "/{messageId}/read", "mock-gift-token-001", "Mock0Msg0001"))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void 실제_서버_API_문서에도_경로가_있다() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.paths").asMap()
                .containsKeys("/v1/fundings/gift/{giftToken}/messages",
                        "/v1/fundings/gift/{giftToken}/messages/summary",
                        "/v1/fundings/gift/{giftToken}/messages/{messageId}/read");
    }
}
