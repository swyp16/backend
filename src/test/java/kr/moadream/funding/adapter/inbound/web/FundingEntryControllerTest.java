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
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FundingEntryControllerTest {

    private static final String LINK = "/v1/fundings/SecretOpen01/entry";
    private static final String CODE = "/v1/fundings/participation-code";
    private static final RequestPostProcessor LOGIN =
            authentication(UsernamePasswordAuthenticationToken.authenticated("Member0Test1", null, List.of()));

    @Autowired
    MockMvcTester mvc;

    @Test
    void 로그인하지_않으면_401이다() {
        assertThat(mvc.get().uri(LINK))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        assertThat(mvc.post().uri(CODE).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"MOA001\"}"))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void 코드가_없으면_400이다() {
        assertThat(mvc.post().uri(CODE).with(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
    }

    @Test
    void 실제_서버_API_문서에도_두_경로가_있다() {
        assertThat(mvc.get().uri("/v3/api-docs"))
                .hasStatusOk()
                .bodyJson().extractingPath("$.paths").asMap()
                .containsKeys("/v1/fundings/{fundingId}/entry", CODE);
    }
}
