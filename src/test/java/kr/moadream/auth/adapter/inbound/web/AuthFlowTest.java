package kr.moadream.auth.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.inbound.SessionUseCase;
import kr.moadream.auth.application.port.inbound.TokenPair;
import kr.moadream.auth.application.port.outbound.RefreshTokenPort;
import kr.moadream.auth.domain.RefreshToken;
import kr.moadream.common.LoginMemberId;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@SpringBootTest(properties = "app.cors.allowed-origins=https://front.example.com")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, AuthFlowTest.ProviderStub.class, AuthFlowTest.LoginMemberIdEcho.class})
class AuthFlowTest {

    private static final String FRONT = "https://front.example.com";
    private static final MutableClock CLOCK = new MutableClock();

    @TestBean
    Clock clock;

    @TestBean(name = "optionalLoginPaths")
    RequestMatcher optionalLoginPaths;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JoinMemberUseCase joinMember;

    @Autowired
    LockMemberUseCase lockMember;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    SessionUseCase sessions;

    @Autowired
    RefreshTokenPort refreshTokens;

    @Autowired
    TransactionTemplate transaction;

    static Clock clock() {
        return CLOCK;
    }

    static RequestMatcher optionalLoginPaths() {
        return PathPatternRequestMatcher.pathPattern("/test/login-member-id/**");
    }

    @BeforeEach
    void setUp() {
        CLOCK.now = Instant.parse("2026-12-02T00:00:00Z");
        jdbc.update("TRUNCATE TABLE members CASCADE");
        jdbc.update("TRUNCATE TABLE terms CASCADE");
        jdbc.update("INSERT INTO terms VALUES ('TermsOfServ1', 'TERMS_OF_SERVICE', 1, '이용약관 1', '2026-12-01', false, now(), now()),"
                + " ('TermsOfServ2', 'TERMS_OF_SERVICE', 2, '이용약관 2', '2026-12-20', true, now(), now()),"
                + " ('PrivacyCons1', 'PRIVACY_CONSENT', 1, '수집 동의 1', '2026-12-20', true, now(), now()),"
                + " ('PrivacyPoli1', 'PRIVACY_POLICY', 1, '처리방침 1', '2026-12-20', true, now(), now())");
    }

    @Test
    void 로그인을_시작하면_제공자로_보낸다() {
        assertThat(mvc.get().uri("/v1/auth/oauth2/kakao"))
                .hasStatus(HttpStatus.FOUND)
                .redirectedUrl()
                .startsWith("https://kauth.kakao.com/oauth/authorize?")
                .contains("scope=profile_nickname%20account_email")
                .contains("redirect_uri=http://localhost/v1/auth/oauth2/callback/kakao");
    }

    @Test
    void 없는_제공자는_404다() {
        assertThat(mvc.get().uri("/v1/auth/oauth2/apple")).hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    void 처음_로그인하면_가입_화면을_거쳐_원래_화면으로_돌아간다() {
        Started login = startLogin("kakao", "/f/ABC123");
        String sessionIdBeforeCallback = login.session().getId();

        MvcTestResult callback = callback(login, "kakao", kakaoUser(7L, "유나"));
        assertThat(callback).hasStatus(HttpStatus.FOUND).redirectedUrl().isEqualTo(FRONT + "/signup");
        assertThat(callback.getResponse().getCookie(AuthCookies.ACCESS)).isNull();
        assertThat(login.session().getId()).isNotEqualTo(sessionIdBeforeCallback);
        assertThat(mvc.get().uri("/v1/members/me").session(login.session())).hasStatus(HttpStatus.UNAUTHORIZED);

        assertThat(mvc.get().uri("/v1/auth/signup").session(login.session()))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("{\"name\":\"유나\",\"email\":\"yuna@kakao.com\"}");

        MvcTestResult signup = signup(login.session(), "{\"name\":\" 김유나 \",\"termsAgreed\":true,\"privacyAgreed\":true}");
        assertThat(signup).hasStatusOk().bodyJson().isLenientlyEqualTo("{\"returnTo\":\"/f/ABC123\"}");
        assertThat(login.session().isInvalid()).isTrue();
        assertThat(jdbc.queryForList("SELECT terms_id FROM member_terms_agreements ORDER BY terms_id", String.class))
                .containsExactly("PrivacyCons1", "TermsOfServ2");

        Cookie access = signup.getResponse().getCookie(AuthCookies.ACCESS);
        assertThat(access.isHttpOnly()).isTrue();
        assertThat(access.getSecure()).isTrue();
        assertThat(mvc.get().uri("/v1/members/me").cookie(access))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("{\"name\":\"김유나\",\"email\":\"yuna@kakao.com\"}");
    }

    @Test
    void 소셜_이름과_이메일이_없어도_직접_적은_이름으로_가입한다() {
        Started login = startLogin("kakao", "/");
        callback(login, "kakao", new DefaultOAuth2User(List.of(), Map.of("id", 8L), "id"));

        assertThat(mvc.get().uri("/v1/auth/signup").session(login.session()))
                .hasStatusOk()
                .bodyJson().isEqualTo("{\"name\":\"\",\"email\":null}");
        assertThat(signup(login.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatusOk();
        assertThat(jdbc.queryForObject("SELECT email IS NULL FROM members", Boolean.class)).isTrue();
    }

    @Test
    void 탈퇴한_계정으로_다시_로그인하면_새_회원으로_가입한다() {
        String old = joinMember.join("KAKAO", "7", null, "유나", CLOCK.now);
        jdbc.update("UPDATE members SET name = '탈퇴한 사용자', email = NULL, provider_user_id = NULL, "
                + "withdrawn_at = now() WHERE id = ?", old);
        Started login = startLogin("kakao", "/");

        assertThat(callback(login, "kakao", kakaoUser(7L, "유나"))).redirectedUrl().isEqualTo(FRONT + "/signup");
        assertThat(signup(login.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatusOk();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members WHERE provider_user_id = '7' AND id <> ?",
                Long.class, old)).isEqualTo(1);
    }

    @Test
    void 계정_연결이_남은_탈퇴_회원에게는_로그인시키지_않는다() {
        String old = joinMember.join("KAKAO", "7", null, "유나", CLOCK.now);
        jdbc.update("UPDATE members SET withdrawn_at = now() WHERE id = ?", old);
        Started login = startLogin("kakao", "/");

        MvcTestResult callback = callback(login, "kakao", kakaoUser(7L, "유나"));
        assertThat(callback).redirectedUrl().isEqualTo(FRONT + "/signup");
        assertThat(callback.getResponse().getCookie(AuthCookies.ACCESS)).isNull();
        MvcTestResult signup = signup(login.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}");
        assertThat(signup).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(signup.getResponse().getCookie(AuthCookies.ACCESS)).isNull();
    }

    @Test
    void 약관에_동의하지_않으면_회원을_만들지_않는다() {
        Started login = startLogin("kakao", "/");
        callback(login, "kakao", kakaoUser(7L, "유나"));

        assertThat(signup(login.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":false}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long.class)).isZero();
    }

    @Test
    void 이미_가입한_계정으로_다시_가입하면_기존_회원으로_로그인하고_동의를_다시_남기지_않는다() {
        Started first = startLogin("kakao", "/");
        callback(first, "kakao", kakaoUser(7L, "유나"));
        Started second = startLogin("kakao", "/");
        callback(second, "kakao", kakaoUser(7L, "유나"));
        assertThat(signup(first.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatusOk();
        CLOCK.now = CLOCK.now.plusSeconds(60);

        MvcTestResult again = signup(second.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}");

        assertThat(again).hasStatusOk();
        assertThat(again.getResponse().getCookie(AuthCookies.ACCESS)).isNotNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForList("SELECT terms_id FROM member_terms_agreements ORDER BY terms_id", String.class))
                .containsExactly("PrivacyCons1", "TermsOfServ2");
    }

    @Test
    void 가입_사이에_약관_새_버전이_생겨도_이미_가입한_회원에게_동의를_남기지_않는다() {
        Started first = startLogin("kakao", "/");
        callback(first, "kakao", kakaoUser(7L, "유나"));
        Started second = startLogin("kakao", "/");
        callback(second, "kakao", kakaoUser(7L, "유나"));
        assertThat(signup(first.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatusOk();
        jdbc.update("UPDATE terms SET active = false WHERE id = 'TermsOfServ2'");
        jdbc.update("INSERT INTO terms VALUES ('TermsOfServ3', 'TERMS_OF_SERVICE', 3, '이용약관 3', '2027-01-01', true, now(), now())");
        CLOCK.now = CLOCK.now.plusSeconds(60);

        assertThat(signup(second.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatusOk();

        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForList("SELECT terms_id FROM member_terms_agreements ORDER BY terms_id", String.class))
                .containsExactly("PrivacyCons1", "TermsOfServ2");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM member_terms_agreements a JOIN members m "
                + "ON m.id = a.member_id WHERE a.agreed_at <> m.terms_agreed_at", Long.class)).isZero();
    }

    @Test
    void 동의받을_약관이_등록되지_않았으면_회원을_만들지_않는다() {
        jdbc.update("UPDATE terms SET active = false WHERE type = 'PRIVACY_CONSENT'");
        Started login = startLogin("kakao", "/");
        callback(login, "kakao", kakaoUser(7L, "유나"));

        assertThat(signup(login.session(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .bodyJson().extractingPath("$.code").isEqualTo("TERMS_NOT_READY");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM member_terms_agreements", Long.class)).isZero();
    }

    @Test
    void 이름이_비면_가입하지_않는다() {
        Started login = startLogin("kakao", "/");
        callback(login, "kakao", kakaoUser(7L, "유나"));

        assertThat(signup(login.session(), "{\"name\":\"  \",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @ParameterizedTest
    @ValueSource(strings = {"a\\u0000b", "\\ud800", "\\u3164", "\\u00a0", "\\u200b", "유\\u202e나", "유\\n나",
            "유\\u2028나", "유\\u2029나", "유\\u2067나", "\\u115f", "\\u1160", "\\uffa0"})
    void 쓸_수_없는_글자가_있는_이름으로는_가입하지_않는다(String name) {
        Started login = startLogin("kakao", "/");
        callback(login, "kakao", kakaoUser(7L, "유나"));

        assertThat(signup(login.session(), "{\"name\":\"" + name + "\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long.class)).isZero();
    }

    @Test
    void 소셜_로그인을_거치지_않고_가입할_수_없다() {
        assertThat(signup(new MockHttpSession(), "{\"name\":\"유나\",\"termsAgreed\":true,\"privacyAgreed\":true}"))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("LOGIN_REQUIRED");
    }

    @Test
    void 가입한_회원은_바로_원래_화면으로_돌아간다() {
        joinMember.join("KAKAO", "7", null, "유나", CLOCK.now);
        Started login = startLogin("kakao", "/f/ABC123");

        MvcTestResult callback = callback(login, "kakao", kakaoUser(7L, "유나"));

        assertThat(callback).hasStatus(HttpStatus.FOUND).redirectedUrl().isEqualTo(FRONT + "/f/ABC123");
        assertThat(callback.getResponse().getCookie(AuthCookies.ACCESS).getValue()).isNotEmpty();
        assertThat(callback.getResponse().getCookie(AuthCookies.REFRESH).getPath()).isEqualTo("/v1/auth");
        assertThat(login.session().isInvalid()).isTrue();
    }

    @Test
    void 프론트_화면_경로가_아니면_홈으로_돌아간다() {
        joinMember.join("KAKAO", "7", null, "유나", CLOCK.now);
        Started login = startLogin("kakao", "https://evil.example.com");

        assertThat(callback(login, "kakao", kakaoUser(7L, "유나")))
                .redirectedUrl().isEqualTo(FRONT + "/");
    }

    @Test
    void 소셜_로그인에_실패하면_제공자를_붙여_로그인_화면으로_보낸다() {
        assertThat(mvc.get().uri("/v1/auth/oauth2/callback/naver?code=x&state=y"))
                .hasStatus(HttpStatus.FOUND)
                .redirectedUrl().isEqualTo(FRONT + "/login?error=naver&returnTo=%2F");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/a+b", "/f/%7Bx%7D", "/f/{x}"})
    void 로그인_실패_주소의_returnTo는_프론트가_읽으면_원래_경로다(String returnTo) {
        Started login = startLogin("kakao", returnTo);

        String location = mvc.get().uri("/v1/auth/oauth2/callback/kakao")
                .param("error", "access_denied")
                .param("state", login.state())
                .session(login.session())
                .exchange().getResponse().getRedirectedUrl();

        assertThat(location).startsWith(FRONT + "/login?error=kakao&returnTo=").doesNotContain("{", "}", "+");
        // 프론트의 URLSearchParams 처럼 + 를 공백으로, %XX 를 글자로 읽는다
        String sent = UriComponentsBuilder.fromUriString(location).build().getQueryParams().getFirst("returnTo");
        assertThat(URLDecoder.decode(sent, StandardCharsets.UTF_8)).isEqualTo(returnTo);
    }

    @Test
    void 제공자가_계정_ID를_주지_않으면_로그인_실패로_보낸다() {
        Started login = startLogin("naver", "/f/ABC123");

        assertThat(callback(login, "naver", new DefaultOAuth2User(List.of(), Map.of("response", Map.of()), "response")))
                .redirectedUrl().isEqualTo(FRONT + "/login?error=naver&returnTo=%2Ff%2FABC123");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long.class)).isZero();
    }

    @Test
    void 연장하면_새_토큰을_주고_바뀐_토큰은_잠시만_받는다() {
        TokenPair tokens = login();

        MvcTestResult first = refresh(tokens.refreshToken());
        assertThat(first).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(first.getResponse().getCookie(AuthCookies.REFRESH).getValue()).isNotEqualTo(tokens.refreshToken());

        CLOCK.now = CLOCK.now.plusSeconds(10);
        assertThat(refresh(tokens.refreshToken())).hasStatus(HttpStatus.NO_CONTENT);

        CLOCK.now = CLOCK.now.plusSeconds(30);
        MvcTestResult reused = refresh(tokens.refreshToken());
        assertThat(reused).hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("SESSION_EXPIRED");
        assertThat(reused.getResponse().getCookie(AuthCookies.ACCESS).getMaxAge()).isZero();
        assertThat(reused.getResponse().getCookie(AuthCookies.REFRESH).getMaxAge()).isZero();

        String rotated = first.getResponse().getCookie(AuthCookies.REFRESH).getValue();
        assertThat(refresh(rotated)).hasStatus(HttpStatus.NO_CONTENT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u3164", "\u00a0", "유\n나"})
    void 예전_규칙으로_저장된_이름이어도_연장하고_다시_로그인한다(String storedName) {
        TokenPair tokens = login();
        jdbc.update("UPDATE members SET name = ?", storedName);

        assertThat(refresh(tokens.refreshToken())).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(callback(startLogin("kakao", "/"), "kakao", kakaoUser(7L, "유나")))
                .hasStatus(HttpStatus.FOUND).redirectedUrl().isEqualTo(FRONT + "/");
    }

    @Test
    void 연장_토큰이_없으면_로그인부터_한다() {
        assertThat(mvc.post().uri("/v1/auth/refresh"))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("LOGIN_REQUIRED");
    }

    @Test
    void 연장하면_그_회원의_만료된_토큰만_지운다() {
        TokenPair tokens = login();
        String me = jdbc.queryForObject("SELECT id FROM members WHERE provider = 'KAKAO'", String.class);
        String other = joinMember.join("NAVER", "8", null, "민수", CLOCK.now);
        Timestamp expired = Timestamp.from(CLOCK.now.minus(Duration.ofDays(1)));
        Timestamp valid = Timestamp.from(CLOCK.now.plus(Duration.ofDays(1)));
        String insert = "INSERT INTO refresh_tokens (id, member_id, family_id, token_hash, expires_at, created_at, "
                + "updated_at) VALUES (?, ?, 'Family000009', ?, ?, now(), now())";
        jdbc.update(insert, "MineExpired1", me, "mine-expired", expired);
        jdbc.update(insert, "MineValid001", me, "mine-valid", valid);
        jdbc.update(insert, "OtherExpired", other, "other-expired", expired);

        assertThat(refresh(tokens.refreshToken())).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(jdbc.queryForList("SELECT id FROM refresh_tokens WHERE family_id = 'Family000009'", String.class))
                .containsExactlyInAnyOrder("MineValid001", "OtherExpired");
    }

    @Test
    void 연장하지_않고_14일이_지나면_만료된다() {
        TokenPair tokens = login();
        CLOCK.now = CLOCK.now.plus(SessionUseCase.REFRESH_TTL);

        assertThat(refresh(tokens.refreshToken()))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("SESSION_EXPIRED");
    }

    @Test
    void 로그아웃하면_그_토큰으로_연장할_수_없다() {
        TokenPair tokens = login();

        MvcTestResult logout = mvc.post().uri("/v1/auth/logout")
                .cookie(new Cookie(AuthCookies.REFRESH, tokens.refreshToken())).exchange();
        assertThat(logout).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(logout.getResponse().getCookie(AuthCookies.ACCESS).getMaxAge()).isZero();

        assertThat(refresh(tokens.refreshToken())).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void 로그아웃하면_같은_로그인에서_이어진_토큰이_모두_끊긴다() {
        TokenPair tokens = login();
        String otherTab = refresh(tokens.refreshToken()).getResponse().getCookie(AuthCookies.REFRESH).getValue();
        String thisTab = refresh(tokens.refreshToken()).getResponse().getCookie(AuthCookies.REFRESH).getValue();
        TokenPair otherDevice = login();

        assertThat(mvc.post().uri("/v1/auth/logout").cookie(new Cookie(AuthCookies.REFRESH, thisTab)))
                .hasStatus(HttpStatus.NO_CONTENT);

        assertThat(refresh(otherTab)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(refresh(otherDevice.refreshToken())).hasStatus(HttpStatus.NO_CONTENT);
    }

    /** 토큰마다 바인드 파라미터를 쓰면 PostgreSQL 한도(65,535개)를 넘는다. */
    @Test
    void 같은_로그인의_토큰이_아주_많아도_로그아웃하면_모두_끊긴다() {
        TokenPair tokens = login();
        jdbc.update("INSERT INTO refresh_tokens (id, member_id, family_id, token_hash, expires_at, created_at, updated_at) "
                + "SELECT lpad(g::text, 12, '0'), member_id, family_id, md5(g::text) || md5(g::text), expires_at, now(), now() "
                + "FROM refresh_tokens, generate_series(1, 70000) g");

        assertThat(mvc.post().uri("/v1/auth/logout").cookie(new Cookie(AuthCookies.REFRESH, tokens.refreshToken())))
                .hasStatus(HttpStatus.NO_CONTENT);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens", Long.class)).isZero();
    }

    @Test
    void 탈퇴한_회원은_연장할_수_없다() {
        TokenPair tokens = login();
        jdbc.update("UPDATE members SET withdrawn_at = now(), provider_user_id = NULL");

        assertThat(refresh(tokens.refreshToken()))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("SESSION_EXPIRED");
    }

    @Test
    void 연장이_끝나기_전에_로그아웃해도_연장으로_받은_토큰까지_끊긴다() throws Exception {
        TokenPair tokens = login();
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            CompletableFuture<Void> refreshing = CompletableFuture.runAsync(
                    () -> transaction.executeWithoutResult(status -> {
                        RefreshToken used = refreshTokens.findByHash(sha256(tokens.refreshToken())).orElseThrow();
                        lockMember.lockActive(used.memberId());
                        locked.countDown();
                        await(release);
                        refreshTokens.save(RefreshToken.issue(used.memberId(), used.familyId(),
                                "issued-while-logging-out", CLOCK.now.plus(SessionUseCase.REFRESH_TTL)));
                    }), threads);
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
            CompletableFuture<Void> loggingOut = CompletableFuture.runAsync(
                    () -> sessions.logout(tokens.refreshToken()), threads);
            Thread.sleep(300);
            release.countDown();
            refreshing.get(5, TimeUnit.SECONDS);
            loggingOut.get(5, TimeUnit.SECONDS);
        } finally {
            threads.shutdown();
        }

        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens", Long.class)).isZero();
    }

    @Test
    void 연장_응답을_놓친_예전_토큰으로_로그아웃해도_이어진_토큰이_끊긴다() {
        TokenPair tokens = login();
        String next = refresh(tokens.refreshToken()).getResponse().getCookie(AuthCookies.REFRESH).getValue();
        CLOCK.now = CLOCK.now.plus(SessionUseCase.REFRESH_REUSE_GRACE).plusSeconds(1);
        login();

        assertThat(mvc.post().uri("/v1/auth/logout").cookie(new Cookie(AuthCookies.REFRESH, tokens.refreshToken())))
                .hasStatus(HttpStatus.NO_CONTENT);
        assertThat(refresh(next)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    @Test
    void 다른_사이트에서_보낸_변경_요청은_막는다() {
        TokenPair tokens = login();

        MvcTestResult crossSite = mvc.post().uri("/v1/auth/logout")
                .header(HttpHeaders.ORIGIN, FRONT)
                .header("Sec-Fetch-Site", "cross-site")
                .cookie(new Cookie(AuthCookies.REFRESH, tokens.refreshToken())).exchange();
        assertThat(crossSite).hasStatus(HttpStatus.FORBIDDEN)
                .headers().hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT);
        assertThat(crossSite.getResponse().getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();

        assertThat(mvc.post().uri("/v1/auth/refresh")
                .header("Sec-Fetch-Site", "same-site")
                .cookie(new Cookie(AuthCookies.REFRESH, tokens.refreshToken())))
                .hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void 로그인하지_않으면_401을_주고_세션을_만들지_않는다() {
        MvcTestResult result = mvc.get().uri("/v1/members/me").exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        assertThat(result.getResponse().getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
    }

    @Test
    void 만료된_토큰으로는_부를_수_없다() {
        Cookie access = new Cookie(AuthCookies.ACCESS, login().accessToken());
        assertThat(mvc.get().uri("/v1/members/me").cookie(access)).hasStatusOk();

        CLOCK.now = CLOCK.now.plus(SessionUseCase.ACCESS_TTL).plusSeconds(1);
        assertThat(mvc.get().uri("/v1/members/me").cookie(access))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void 로그인_없이_여는_경로는_깨진_토큰이_있어도_열린다() {
        assertThat(mvc.get().uri("/actuator/health").cookie(new Cookie(AuthCookies.ACCESS, "broken")))
                .hasStatusOk();
    }

    @Test
    void 로그인이_선택인_경로는_로그인하지_않으면_회원_ID_없이_연다() {
        assertThat(mvc.get().uri(LoginMemberIdEcho.OPTIONAL))
                .hasStatusOk()
                .bodyJson().extractingPath("$.memberId").isNull();
    }

    @Test
    void 로그인이_선택인_경로는_로그인했으면_회원_ID를_받는다() {
        Cookie access = new Cookie(AuthCookies.ACCESS, login().accessToken());
        String memberId = jdbc.queryForObject("SELECT id FROM members", String.class);

        for (String path : new String[] {LoginMemberIdEcho.OPTIONAL, LoginMemberIdEcho.REQUIRED}) {
            assertThat(mvc.get().uri(path).cookie(access))
                    .hasStatusOk()
                    .bodyJson().extractingPath("$.memberId").isEqualTo(memberId);
        }
    }

    @Test
    void 로그인이_선택인_경로도_만료되거나_깨진_토큰이면_로그인이_필요한_API와_같은_401이다() {
        Cookie expired = new Cookie(AuthCookies.ACCESS, login().accessToken());
        CLOCK.now = CLOCK.now.plus(SessionUseCase.ACCESS_TTL).plusSeconds(1);

        for (Cookie access : new Cookie[] {expired, new Cookie(AuthCookies.ACCESS, "broken")}) {
            for (String path : new String[] {"/v1/members/me", LoginMemberIdEcho.OPTIONAL}) {
                MvcTestResult result = mvc.get().uri(path).header(HttpHeaders.ORIGIN, FRONT).cookie(access).exchange();

                assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED)
                        .hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .headers()
                        .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT)
                        .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
                assertThat(result).bodyJson().isLenientlyEqualTo("""
                        {"status":401,"title":"Unauthorized","detail":"로그인이 필요합니다.","code":"UNAUTHORIZED"}""");
            }
        }
    }

    @Test
    void 로그인_없이_열린_경로에서_필수_회원_ID를_받으면_익명이어도_401이다() {
        MvcTestResult result = mvc.get().uri(LoginMemberIdEcho.REQUIRED).header(HttpHeaders.ORIGIN, FRONT).exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED)
                .headers().hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void 회원_ID를_String이_아닌_타입으로_받으면_로그인_여부와_상관없이_실패한다() {
        Cookie access = new Cookie(AuthCookies.ACCESS, login().accessToken());

        for (MvcTestResult result : List.of(mvc.get().uri(LoginMemberIdEcho.WRONG_TYPE).exchange(),
                mvc.get().uri(LoginMemberIdEcho.WRONG_TYPE).cookie(access).exchange())) {
            assertThat(result).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(result.getMvcResult().getResolvedException()).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("wrongType");
        }
    }

    @Test
    void API_문서는_로그인_없이_열린다() {
        assertThat(mvc.get().uri("/swagger-ui.html")).hasStatus(HttpStatus.FOUND);
    }

    @Test
    void API_문서에_로그인_시작이_있고_로그인과_가입은_한_태그다() {
        MvcTestResult docs = mvc.get().uri("/v3/api-docs").exchange();
        String start = "$.paths['/v1/auth/oauth2/{provider}'].get";

        assertThat(docs).hasStatusOk();
        assertThat(docs).bodyJson().extractingPath(start + ".summary").isEqualTo("로그인 시작");
        assertThat(docs).bodyJson().extractingPath(start + ".parameters[*].name").asArray()
                .containsExactly("provider", "returnTo");
        assertThat(docs).bodyJson().extractingPath(start + ".parameters[0].schema.enum").asArray()
                .containsExactly("google", "kakao", "naver");
        assertThat(docs).bodyJson().extractingPath(start + ".parameters[0].in").isEqualTo("path");
        assertThat(docs).bodyJson().extractingPath(start + ".parameters[0].required").isEqualTo(true);
        assertThat(docs).bodyJson().extractingPath(start + ".parameters[1].in").isEqualTo("query");
        assertThat(docs).bodyJson().extractingPath(start + ".parameters[1].required").isEqualTo(false);
        assertThat(docs).bodyJson().extractingPath(start + ".responses").asMap().containsOnlyKeys("302", "404");
        for (String operation : new String[] {start, "$.paths['/v1/auth/signup'].get", "$.paths['/v1/auth/signup'].post",
                "$.paths['/v1/auth/refresh'].post", "$.paths['/v1/auth/logout'].post"}) {
            assertThat(docs).bodyJson().extractingPath(operation + ".tags").asArray().containsExactly("로그인·가입");
        }
    }

    @Test
    void 정해_둔_경로_밖은_로그인이_필요하다() {
        assertThat(mvc.get().uri("/v1/auth/unknown")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.get().uri("/login")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void 허용한_Origin은_쿠키를_실어_부를_수_있다() {
        assertThat(mvc.options().uri("/v1/members/me")
                .header(HttpHeaders.ORIGIN, FRONT)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "DELETE")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type, x-test-header"))
                .hasStatusOk()
                .headers()
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT)
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true")
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, "DELETE")
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "content-type, x-test-header")
                .hasValue(HttpHeaders.ACCESS_CONTROL_MAX_AGE, "1800");
        assertThat(mvc.get().uri("/v1/terms").header(HttpHeaders.ORIGIN, FRONT))
                .hasStatusOk()
                .headers()
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT)
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
    }

    @Test
    void 허용한_Origin은_로그인이_필요하다는_401도_읽을_수_있다() {
        MvcTestResult result = mvc.get().uri("/v1/members/me").header(HttpHeaders.ORIGIN, FRONT).exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED)
                .headers()
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT)
                .hasValue(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true");
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        assertThat(result.getResponse().getHeaders(HttpHeaders.VARY)).contains(HttpHeaders.ORIGIN);
    }

    @Test
    void 허용하지_않은_Origin에는_CORS_헤더를_주지_않는다() {
        for (String path : new String[] {"/v1/members/me", "/v1/terms"}) {
            assertThat(mvc.get().uri(path).header(HttpHeaders.ORIGIN, "https://other.example.com"))
                    .hasStatus(HttpStatus.FORBIDDEN)
                    .headers().doesNotContainHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
        }
    }

    private record Started(MockHttpSession session, String state) {
    }

    private Started startLogin(String provider, String returnTo) {
        MvcTestResult result = mvc.get().uri("/v1/auth/oauth2/" + provider).param("returnTo", returnTo).exchange();
        assertThat(result).hasStatus(HttpStatus.FOUND);
        String state = UriComponentsBuilder.fromUriString(result.getResponse().getRedirectedUrl()).build()
                .getQueryParams().getFirst("state");
        return new Started((MockHttpSession) result.getRequest().getSession(false),
                URLDecoder.decode(state, StandardCharsets.UTF_8));
    }

    private MvcTestResult callback(Started login, String provider, OAuth2User user) {
        ProviderStub.user = user;
        return mvc.get().uri("/v1/auth/oauth2/callback/" + provider)
                .param("code", "code")
                .param("state", login.state())
                .session(login.session())
                .exchange();
    }

    private static OAuth2User kakaoUser(long id, String nickname) {
        Map<String, Object> attributes = Map.of("id", id, "kakao_account",
                Map.of("email", "yuna@kakao.com", "profile", Map.of("nickname", nickname)));
        return new DefaultOAuth2User(List.of(), attributes, "id");
    }

    private MvcTestResult signup(MockHttpSession session, String body) {
        return mvc.post().uri("/v1/auth/signup").session(session)
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private TokenPair login() {
        joinMember.join("KAKAO", "7", null, "유나", CLOCK.now);
        MvcTestResult callback = callback(startLogin("kakao", "/"), "kakao", kakaoUser(7L, "유나"));
        return new TokenPair(callback.getResponse().getCookie(AuthCookies.ACCESS).getValue(),
                callback.getResponse().getCookie(AuthCookies.REFRESH).getValue());
    }

    private MvcTestResult refresh(String refreshToken) {
        return mvc.post().uri("/v1/auth/refresh").cookie(new Cookie(AuthCookies.REFRESH, refreshToken)).exchange();
    }

    /** 로그인이 선택인 경로(optionalLoginPaths)에 붙인 테스트용 API. 받은 회원 ID를 그대로 돌려준다. */
    @RestController
    static class LoginMemberIdEcho {

        static final String OPTIONAL = "/test/login-member-id/optional";
        static final String REQUIRED = "/test/login-member-id/required";
        static final String WRONG_TYPE = "/test/login-member-id/wrong-type";

        @GetMapping(OPTIONAL)
        Map<String, String> optional(@LoginMemberId(required = false) String memberId) {
            return Collections.singletonMap("memberId", memberId);
        }

        @GetMapping(REQUIRED)
        Map<String, String> required(@LoginMemberId String memberId) {
            return Collections.singletonMap("memberId", memberId);
        }

        @GetMapping(WRONG_TYPE)
        Map<String, Long> wrongType(@LoginMemberId(required = false) Long memberId) {
            return Collections.singletonMap("memberId", memberId);
        }
    }

    /** 제공자의 토큰 발급과 사용자 정보 조회를 대신한다. */
    @TestConfiguration(proxyBeanMethods = false)
    static class ProviderStub {

        static volatile OAuth2User user;

        @Bean
        OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> stubTokenResponseClient() {
            return request -> OAuth2AccessTokenResponse.withToken("provider-token")
                    .tokenType(OAuth2AccessToken.TokenType.BEARER)
                    .expiresIn(3600)
                    .build();
        }

        @Bean
        OAuth2UserService<OAuth2UserRequest, OAuth2User> stubUserService() {
            return request -> user;
        }
    }

    static final class MutableClock extends Clock {

        Instant now;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
