package kr.moadream.terms.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.terms.application.port.inbound.RegisterTermsUseCase;
import kr.moadream.terms.application.port.inbound.TermsConflictException;
import kr.moadream.terms.domain.TermsType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest(properties = "app.admin.secret-key=admin-http-test-key")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TermsAdminControllerTest {

    private static final String ADMIN = "/v1/admin/terms";
    private static final String HEADER = "X-Backoffice-Secret-Key";
    private static final String TEST_KEY = "admin-http-test-key";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    RegisterTermsUseCase registerTerms;

    @BeforeEach
    void setUp() {
        jdbc.update("TRUNCATE TABLE terms CASCADE");
    }

    @Test
    void 키가_없거나_틀리면_등록하지_않는다() {
        String body = "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"제1조\",\"effectiveDate\":\"2026-12-20\"}";
        assertThat(mvc.post().uri(ADMIN).contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(HttpStatus.UNAUTHORIZED).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        assertThat(mvc.post().uri(ADMIN).header(HEADER, "wrong").contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM terms", Long.class)).isZero();
    }

    @Test
    void 등록하면_다음_버전이_바로_지금_버전이_되고_이전_버전은_내려간다() {
        MvcTestResult first = register("{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"예전\",\"effectiveDate\":\"2026-12-01\"}");
        assertThat(first).hasStatus(HttpStatus.CREATED).bodyJson().isLenientlyEqualTo("""
                {"type":"TERMS_OF_SERVICE","version":1,"content":"예전","effectiveDate":"2026-12-01"}""");
        register("{\"type\":\"PRIVACY_POLICY\",\"content\":\"처리방침\",\"effectiveDate\":\"2026-12-01\"}");

        assertThat(register("{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"제1조\\n\\t목적\",\"effectiveDate\":\"2026-12-20\"}"))
                .hasStatus(HttpStatus.CREATED).bodyJson().extractingPath("$.version").isEqualTo(2);

        assertThat(jdbc.queryForList("SELECT version || ':' || active FROM terms WHERE type = 'TERMS_OF_SERVICE' "
                + "ORDER BY version", String.class)).containsExactly("1:false", "2:true");
        assertThat(mvc.get().uri("/v1/terms/TERMS_OF_SERVICE")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"content":"제1조\\n\\t목적","effectiveDate":"2026-12-20"}""");
        assertThat(mvc.get().uri("/v1/terms/PRIVACY_POLICY")).hasStatusOk();
    }

    @Test
    void 원문의_줄바꿈과_탭은_그대로_저장한다() {
        assertThat(register("{\"type\":\"PRIVACY_POLICY\",\"content\":\"제1조\\r\\n\\t목적\\n제2조\",\"effectiveDate\":\"2026-12-20\"}"))
                .hasStatus(HttpStatus.CREATED);
        assertThat(jdbc.queryForObject("SELECT content FROM terms", String.class)).isEqualTo("제1조\r\n\t목적\n제2조");
    }

    @Test
    void 잘못된_요청은_400이고_저장하지_않는다() {
        String tooLong = "가".repeat(RegisterTermsUseCase.CONTENT_MAX_LENGTH + 1);
        for (String body : List.of(
                "{\"type\":\"REFUND_POLICY\",\"content\":\"본문\",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"본문\",\"effectiveDate\":\"2026.12.20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\" \",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"본문\"}",
                "{\"content\":\"본문\",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"" + tooLong + "\",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"a\\u0000b\",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"a\\u001bb\",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"a\\u0085b\",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"a\\u009fb\",\"effectiveDate\":\"2026-12-20\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"본문\",\"effectiveDate\":\"+999999999-12-31\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"본문\",\"effectiveDate\":\"-4714-01-01\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"본문\",\"effectiveDate\":\"+10000-01-01\"}",
                "{\"type\":\"TERMS_OF_SERVICE\",\"content\":\"본문\",\"effectiveDate\":\"0000-01-01\"}")) {
            assertThat(register(body)).hasStatus(HttpStatus.BAD_REQUEST)
                    .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM terms", Long.class)).isZero();
    }

    @Test
    void 같은_종류를_동시에_등록해도_버전이_겹치거나_지금_버전이_둘이_되지_않는다() throws Exception {
        int threads = 6;
        CyclicBarrier start = new CyclicBarrier(threads);
        List<CompletableFuture<String>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            String content = "본문 " + i;
            results.add(CompletableFuture.supplyAsync(() -> {
                try {
                    start.await();
                    registerTerms.register(TermsType.PRIVACY_CONSENT, content, LocalDate.of(2026, 12, 20));
                    return "created";
                } catch (TermsConflictException e) {
                    return "conflict";
                } catch (Exception e) {
                    return e.toString();
                }
            }));
        }
        List<String> outcomes = results.stream().map(CompletableFuture::join).toList();

        assertThat(outcomes).allMatch(outcome -> outcome.equals("created") || outcome.equals("conflict"));
        long created = outcomes.stream().filter("created"::equals).count();
        assertThat(created).isPositive();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM terms", Long.class)).isEqualTo(created);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM terms WHERE active", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT max(version) FROM terms", Long.class)).isEqualTo(created);
    }

    private MvcTestResult register(String body) {
        return mvc.post().uri(ADMIN).header(HEADER, TEST_KEY).contentType(MediaType.APPLICATION_JSON).content(body)
                .exchange();
    }
}
