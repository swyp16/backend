package kr.moadream.funding.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import java.util.List;
import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MyActivityControllerTest {

    private static final String[] TABS = {"/v1/fundings/me/opened", "/v1/fundings/me/participated",
        "/v1/fundings/me/received"};
    private static final RequestPostProcessor LOGIN =
            authentication(UsernamePasswordAuthenticationToken.authenticated("Member0Test1", null, List.of()));

    @Autowired
    MockMvcTester mvc;

    @Test
    void 로그인하지_않으면_401이다() {
        for (String tab : TABS) {
            assertThat(mvc.get().uri(tab))
                    .hasStatus(HttpStatus.UNAUTHORIZED)
                    .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        }
    }

    @Test
    void 펀딩_기능이_들어오기_전까지_로그인하면_404다() {
        for (String tab : TABS) {
            assertThat(mvc.get().uri(tab).with(LOGIN))
                    .hasStatus(HttpStatus.NOT_FOUND)
                    .bodyJson().isLenientlyEqualTo("""
                            {"status":404,"detail":"리소스를 찾을 수 없습니다.","code":"NOT_FOUND"}""");
        }
    }

    @Test
    void 잘못된_page는_404보다_먼저_400이다() {
        for (String tab : TABS) {
            assertThat(mvc.get().uri(tab).param("page", "-1").with(LOGIN))
                    .hasStatus(HttpStatus.BAD_REQUEST)
                    .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        }
    }

    @Test
    void 실제_서버_API_문서에도_세_경로가_있다() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.paths").asMap().containsKeys(TABS);
    }
}
