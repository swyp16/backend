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
class FundingCollectionControllerTest {

    private static final String[] PATHS = {"/v1/fundings/{fundingId}/collection",
        "/v1/fundings/{fundingId}/collection/participations"};
    private static final RequestPostProcessor LOGIN =
            authentication(UsernamePasswordAuthenticationToken.authenticated("Member0Test1", null, List.of()));

    @Autowired
    MockMvcTester mvc;

    @Test
    void 로그인하지_않으면_401이다() {
        for (String path : PATHS) {
            assertThat(mvc.get().uri(path, "Fund0000Test"))
                    .hasStatus(HttpStatus.UNAUTHORIZED)
                    .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        }
    }

    @Test
    void 참여_기능이_들어오기_전까지_로그인하면_404다() {
        for (String path : PATHS) {
            assertThat(mvc.get().uri(path, "Fund0000Test").with(LOGIN))
                    .hasStatus(HttpStatus.NOT_FOUND)
                    .bodyJson().isLenientlyEqualTo("""
                            {"status":404,"detail":"리소스를 찾을 수 없습니다.","code":"NOT_FOUND"}""");
        }
    }

    @Test
    void 잘못된_tab과_page는_404보다_먼저_400이다() {
        assertThat(mvc.get().uri(PATHS[1], "Fund0000Test").param("tab", "DONE").with(LOGIN))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        assertThat(mvc.get().uri(PATHS[1], "Fund0000Test").param("page", "-1").with(LOGIN))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
    }

    @Test
    void 실제_서버_API_문서에도_두_경로가_있다() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.paths").asMap().containsKeys(PATHS);
    }
}
