package kr.moadream.member.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.List;
import java.util.Map;
import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;

@SpringBootTest(properties = {"app.admin.secret-key=member-admin-test-key",
        "app.cors.allowed-origins=https://front.example.com"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MemberAdminApplicationTest {

    private static final String HEADER = "X-Backoffice-Secret-Key";
    private static final String KEY = "member-admin-test-key";
    private static final DateTimeFormatter JSON_INSTANT = new DateTimeFormatterBuilder().appendInstant(6).toFormatter();
    private static final OffsetDateTime T0 = OffsetDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneOffset.UTC);
    private static final String YUNA = "memberYuna01";
    private static final String MINHO = "memberMinho1";
    private static final String MISSING = "memberNone01";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("TRUNCATE TABLE members CASCADE");
        insertMember(YUNA, "KAKAO", "김유나", "yuna@kakao.com");
        insertMember(MINHO, "NAVER", "이민호", "minho@naver.com");
        insertRefreshToken("token0Yuna01", YUNA, "a");
        insertRefreshToken("token0Yuna02", YUNA, "b");
        insertRefreshToken("token0Minho1", MINHO, "c");
    }

    @Test
    void 키가_없거나_틀리면_401이고_아무것도_바꾸지_않는다() {
        List<Map<String, Object>> before = snapshot();

        for (String key : new String[] {null, "wrong-test-key"}) {
            expectUnauthorized(withKey(mvc.get().uri("/v1/admin/members"), key));
            expectUnauthorized(withKey(mvc.get().uri("/v1/admin/members/counts"), key));
            expectUnauthorized(withKey(mvc.get().uri("/v1/admin/members/{id}", YUNA), key));
            expectUnauthorized(withKey(mvc.post().uri("/v1/admin/members/{id}/withdraw", YUNA), key));
        }

        assertThat(snapshot()).isEqualTo(before);
    }

    @Test
    void 정상_키로_목록과_건수와_상세를_읽고_없는_회원은_404다() {
        assertThat(admin(mvc.get().uri("/v1/admin/members?q={q}", "유나")))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"items":[{"id":"memberYuna01","provider":"KAKAO","name":"김유나","email":"yuna@kakao.com",
                         "joinedAt":"2026-12-01T00:00:00.000000Z","termsAgreedAt":"2026-12-01T00:00:00.000000Z",
                         "withdrawnAt":null}],
                         "page":0,"size":20,"totalCount":1,"hasNext":false}""");
        assertThat(admin(mvc.get().uri("/v1/admin/members/counts?provider=NAVER")))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("""
                        {"activeCount":1,"withdrawnCount":0}""");
        assertThat(admin(mvc.get().uri("/v1/admin/members/{id}", MINHO)))
                .hasStatusOk()
                .bodyJson().extractingPath("$.name").isEqualTo("이민호");
        expectMemberNotFound(admin(mvc.get().uri("/v1/admin/members/{id}", MISSING)));
        expectMemberNotFound(admin(mvc.get().uri("/v1/admin/members/{id}", MINHO.toUpperCase())));
    }

    @Test
    void 탈퇴하면_개인정보를_지우고_그_회원의_연장_토큰만_지우며_다시_탈퇴해도_204다() {
        var result = admin(mvc.post().uri("/v1/admin/members/{id}/withdraw", YUNA)).exchange();

        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result.getResponse().getContentAsByteArray()).isEmpty();
        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM members WHERE id = ?", YUNA);
        assertThat(row.get("name")).isEqualTo("탈퇴한 사용자");
        assertThat(row.get("email")).isNull();
        assertThat(row.get("provider_user_id")).isNull();
        assertThat(row.get("provider")).isEqualTo("KAKAO");
        Instant withdrawnAt = jdbc.queryForObject("SELECT withdrawn_at FROM members WHERE id = ?", Instant.class, YUNA);
        assertThat(withdrawnAt).isNotNull();
        assertThat(jdbc.queryForList("SELECT id FROM refresh_tokens", String.class)).containsExactly("token0Minho1");
        assertThat(jdbc.queryForMap("SELECT name, email FROM members WHERE id = ?", MINHO))
                .containsEntry("name", "이민호")
                .containsEntry("email", "minho@naver.com");

        assertThat(admin(mvc.get().uri("/v1/admin/members/{id}", YUNA)))
                .hasStatusOk()
                .bodyJson().extractingPath("$.withdrawnAt").isEqualTo(JSON_INSTANT.format(withdrawnAt));

        assertThat(admin(mvc.post().uri("/v1/admin/members/{id}/withdraw", YUNA))).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(jdbc.queryForObject("SELECT withdrawn_at FROM members WHERE id = ?", Instant.class, YUNA))
                .isEqualTo(withdrawnAt);
    }

    @Test
    void 없는_회원을_탈퇴시키면_404다() {
        List<Map<String, Object>> before = snapshot();

        expectMemberNotFound(admin(mvc.post().uri("/v1/admin/members/{id}/withdraw", MISSING)));

        assertThat(snapshot()).isEqualTo(before);
    }

    @Test
    void 서버끼리_부르는_API라_허용한_Origin에도_CORS_헤더를_주지_않는다() {
        String front = "https://front.example.com";
        assertThat(mvc.get().uri("/v1/admin/members/counts").header(HttpHeaders.ORIGIN, front))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .headers().doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
        assertThat(admin(mvc.get().uri("/v1/admin/members/counts")).header(HttpHeaders.ORIGIN, front))
                .hasStatus(HttpStatus.OK)
                .headers().doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    private void expectUnauthorized(MockMvcRequestBuilder request) {
        assertThat(request)
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    private void expectMemberNotFound(MockMvcRequestBuilder request) {
        assertThat(request)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
    }

    private static MockMvcRequestBuilder admin(MockMvcRequestBuilder request) {
        return withKey(request, KEY);
    }

    private static MockMvcRequestBuilder withKey(MockMvcRequestBuilder request, String key) {
        return key == null ? request : request.header(HEADER, key);
    }

    private List<Map<String, Object>> snapshot() {
        return jdbc.queryForList("""
                SELECT m.*, (SELECT count(*) FROM refresh_tokens t WHERE t.member_id = m.id) AS tokens
                FROM members m ORDER BY m.id
                """);
    }

    private void insertMember(String id, String provider, String name, String email) {
        jdbc.update("""
                INSERT INTO members (id, provider, provider_user_id, email, name, terms_agreed_at, withdrawn_at,
                                     created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, NULL, ?, ?)
                """, id, provider, id, email, name, T0, T0, T0);
    }

    private void insertRefreshToken(String id, String memberId, String hashChar) {
        jdbc.update("""
                INSERT INTO refresh_tokens (id, member_id, family_id, token_hash, expires_at, rotated_at,
                                            created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, NULL, ?, ?)
                """, id, memberId, id, hashChar.repeat(64), T0.plusDays(14), T0, T0);
    }
}
