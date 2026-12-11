package kr.moadream.terms.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.terms.application.port.inbound.RegisterTermsUseCase;
import kr.moadream.terms.application.port.inbound.TermsConflictException;
import kr.moadream.terms.domain.Terms;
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

// 동시 등록 테스트가 교착을 기본 1초 대신 50ms 만에 끊게 해 라운드를 여러 번 돌려도 빨리 끝나게 한다.
@SpringBootTest(properties = {"app.admin.secret-key=admin-http-test-key",
        "spring.datasource.hikari.connection-init-sql=SET deadlock_timeout = '50ms'"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TermsAdminControllerTest {

    private static final String ADMIN = "/v1/admin/terms";
    private static final String HEADER = "X-Backoffice-Secret-Key";
    private static final String TEST_KEY = "admin-http-test-key";
    private static final int THREADS = 6;
    private static final int ROUNDS = 30;
    private static final long MAX_JITTER_MICROS = 5_000L;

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
        // 도착을 조금씩 어긋나게 해야 먼저 커밋한 등록을 보는 쪽과 못 보는 쪽이 섞여, 유일 검사끼리 기다리는 교착까지 난다.
        Random jitter = new Random(16);
        for (int round = 0; round < ROUNDS; round++) {
            jdbc.update("TRUNCATE TABLE terms CASCADE");
            List<String> outcomes = registerConcurrently(jitter);

            assertThat(outcomes).as("라운드 %d", round)
                    .allMatch(outcome -> outcome.equals("created") || outcome.equals("conflict"));
            long created = outcomes.stream().filter("created"::equals).count();
            assertThat(created).isPositive();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM terms", Long.class)).isEqualTo(created);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM terms WHERE active", Long.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT max(version) FROM terms", Long.class)).isEqualTo(created);
        }
    }

    private List<String> registerConcurrently(Random jitter) {
        CyclicBarrier start = new CyclicBarrier(THREADS);
        List<CompletableFuture<String>> results = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            String content = "본문 " + i;
            long delayMicros = jitter.nextLong(MAX_JITTER_MICROS);
            results.add(CompletableFuture.supplyAsync(() -> {
                try {
                    start.await();
                    TimeUnit.MICROSECONDS.sleep(delayMicros);
                    registerTerms.register(TermsType.PRIVACY_CONSENT, content, LocalDate.of(2026, 12, 20));
                    return "created";
                } catch (TermsConflictException e) {
                    return "conflict";
                } catch (Exception e) {
                    return e.toString();
                }
            }));
        }
        return results.stream().map(CompletableFuture::join).toList();
    }

    @Test
    void 키가_없거나_틀리면_목록과_단건을_주지_않는다() {
        String id = registerTerms.register(TermsType.TERMS_OF_SERVICE, "본문", LocalDate.of(2026, 12, 1)).id();
        for (String uri : List.of(ADMIN + "?type=TERMS_OF_SERVICE", ADMIN + "/" + id)) {
            assertThat(mvc.get().uri(uri)).hasStatus(HttpStatus.UNAUTHORIZED)
                    .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
            assertThat(mvc.get().uri(uri).header(HEADER, "wrong")).hasStatus(HttpStatus.UNAUTHORIZED);
        }
    }

    @Test
    void 목록은_고른_종류의_버전을_최신순으로_원문_없이_페이지로_준다() {
        for (int i = 1; i <= 3; i++) {
            registerTerms.register(TermsType.TERMS_OF_SERVICE, "본문 " + i, LocalDate.of(2026, 12, i));
        }
        registerTerms.register(TermsType.PRIVACY_POLICY, "처리방침", LocalDate.of(2026, 12, 1));

        MvcTestResult first = get(ADMIN + "?type=TERMS_OF_SERVICE&size=2");
        assertThat(first).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"items":[
                  {"type":"TERMS_OF_SERVICE","version":3,"effectiveDate":"2026-12-03","active":true},
                  {"type":"TERMS_OF_SERVICE","version":2,"effectiveDate":"2026-12-02","active":false}],
                 "page":0,"size":2,"totalCount":3,"hasNext":true}""");
        assertThat(first).bodyJson().extractingPath("$.items[*].version").asArray().containsExactly(3, 2);
        assertThat(first).bodyJson().doesNotHavePath("$.items[0].content");
        assertThat(first).bodyJson().extractingPath("$.items[0].createdAt").asString()
                .matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{6}Z");
        assertThat(first).bodyJson().extractingPath("$.items[0].id").asString().hasSize(12);

        assertThat(get(ADMIN + "?type=TERMS_OF_SERVICE&page=1&size=2")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"items":[{"version":1,"active":false}],"page":1,"size":2,"totalCount":3,"hasNext":false}""");
        assertThat(get(ADMIN + "?type=TERMS_OF_SERVICE")).bodyJson().extractingPath("$.size").isEqualTo(20);
    }

    @Test
    void 버전이_없는_종류는_빈_목록이다() {
        registerTerms.register(TermsType.TERMS_OF_SERVICE, "본문", LocalDate.of(2026, 12, 1));
        assertThat(get(ADMIN + "?type=PRIVACY_CONSENT")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"items":[],"page":0,"size":20,"totalCount":0,"hasNext":false}""");
    }

    @Test
    void 목록의_종류가_없거나_틀리거나_페이지가_범위_밖이면_400이다() {
        for (String query : List.of("", "?type=", "?type=REFUND_POLICY", "?type=terms_of_service",
                "?type=TERMS_OF_SERVICE&page=-1", "?type=TERMS_OF_SERVICE&size=0",
                "?type=TERMS_OF_SERVICE&size=101", "?type=TERMS_OF_SERVICE&page=abc")) {
            assertThat(get(ADMIN + query)).hasStatus(HttpStatus.BAD_REQUEST)
                    .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        }
    }

    @Test
    void 단건은_원문을_포함하고_지난_버전도_준다() {
        Terms past = registerTerms.register(TermsType.PRIVACY_CONSENT, "예전\n원문", LocalDate.of(2026, 12, 1));
        Terms current = registerTerms.register(TermsType.PRIVACY_CONSENT, "지금 원문", LocalDate.of(2026, 12, 20));

        assertThat(get(ADMIN + "/" + past.id())).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"id":"%s","type":"PRIVACY_CONSENT","version":1,"content":"예전\\n원문","effectiveDate":"2026-12-01",
                 "active":false}""".formatted(past.id()));
        assertThat(get(ADMIN + "/" + current.id())).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"id":"%s","version":2,"content":"지금 원문","active":true}""".formatted(current.id()));
        assertThat(get(ADMIN + "/" + current.id())).bodyJson().extractingPath("$.createdAt").isNotNull();
    }

    @Test
    void 없는_약관은_404다() {
        assertThat(get(ADMIN + "/NoSuchTerms1")).hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("TERMS_NOT_FOUND");
    }

    private MvcTestResult get(String uri) {
        return mvc.get().uri(uri).header(HEADER, TEST_KEY).exchange();
    }

    private MvcTestResult register(String body) {
        return mvc.post().uri(ADMIN).header(HEADER, TEST_KEY).contentType(MediaType.APPLICATION_JSON).content(body)
                .exchange();
    }
}
