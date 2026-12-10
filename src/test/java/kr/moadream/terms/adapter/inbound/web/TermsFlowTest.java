package kr.moadream.terms.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TermsFlowTest {

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("TRUNCATE TABLE terms CASCADE");
        jdbc.update("INSERT INTO terms VALUES ('PrivacyPoli1', 'PRIVACY_POLICY', 1, '처리방침', '2026-12-20', true, now(), now()),"
                + " ('TermsOfServ1', 'TERMS_OF_SERVICE', 1, '예전 약관', '2026-12-01', false, now(), now()),"
                + " ('TermsOfServ2', 'TERMS_OF_SERVICE', 2, '제1조\n목적', '2026-12-20', true, now(), now())");
    }

    @Test
    void 로그인_없이_종류마다_지금_버전을_종류_순서로_본다() {
        assertThat(mvc.get().uri("/v1/terms")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                [{"type":"TERMS_OF_SERVICE","title":"이용약관","content":"제1조\\n목적","effectiveDate":"2026-12-20"},
                 {"type":"PRIVACY_POLICY","title":"개인정보처리방침","content":"처리방침","effectiveDate":"2026-12-20"}]
                """);
        assertThat(mvc.get().uri("/v1/terms/TERMS_OF_SERVICE")).hasStatusOk()
                .bodyJson().extractingPath("$.content").isEqualTo("제1조\n목적");
    }

    @Test
    void 없는_종류나_지금_버전이_없는_종류는_404다() {
        assertThat(mvc.get().uri("/v1/terms/PRIVACY_CONSENT")).hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("TERMS_NOT_FOUND");
        assertThat(mvc.get().uri("/v1/terms/terms_of_service")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void 종류마다_지금_버전은_하나뿐이다() {
        assertThatThrownBy(() -> jdbc.update("UPDATE terms SET active = true"))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
