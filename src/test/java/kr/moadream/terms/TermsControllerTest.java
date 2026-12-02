package kr.moadream.terms;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(TermsController.class)
@Import(TermsService.class)
class TermsControllerTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void 약관_목록을_조회한다() {
        assertThat(mvc.get().uri("/v1/terms").exchange())
                .hasStatusOk()
                .bodyJson().extractingPath("$.length()").isEqualTo(3);
    }

    @Test
    void 약관_하나를_조회한다() {
        assertThat(mvc.get().uri("/v1/terms/PRIVACY_POLICY").exchange())
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.title").isEqualTo("개인정보처리방침");
    }

    @Test
    void 없는_약관은_404와_TERMS_NOT_FOUND를_내린다() {
        assertThat(mvc.get().uri("/v1/terms/ABC").exchange())
                .hasStatus(404)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.code").isEqualTo("TERMS_NOT_FOUND");
    }
}
