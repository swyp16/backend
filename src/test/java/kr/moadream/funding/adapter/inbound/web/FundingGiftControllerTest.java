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
class FundingGiftControllerTest {

    private static final String PATH = "/v1/fundings/gift/{giftToken}";

    @Autowired
    MockMvcTester mvc;

    @Test
    void 로그인하지_않아도_401이_아니라_404다() {
        assertThat(mvc.get().uri(PATH, "any-token"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().isLenientlyEqualTo("""
                        {"status":404,"detail":"리소스를 찾을 수 없습니다.","code":"NOT_FOUND"}""");
    }

    @Test
    void 선물_공개_조회가_들어오기_전까지_어떤_토큰이든_404다() {
        assertThat(mvc.get().uri(PATH, "mock-gift-token-001"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    void 실제_서버_API_문서에도_경로가_있다() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.paths").asMap().containsKey("/v1/fundings/gift/{giftToken}");
    }
}
