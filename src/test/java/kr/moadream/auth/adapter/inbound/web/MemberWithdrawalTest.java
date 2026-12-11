package kr.moadream.auth.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.inbound.SessionUseCase;
import kr.moadream.auth.application.port.inbound.SignupUseCase;
import kr.moadream.auth.application.port.inbound.SocialLoginUseCase;
import kr.moadream.auth.application.port.inbound.SocialProfile;
import kr.moadream.auth.application.port.inbound.TokenPair;
import kr.moadream.auth.application.port.outbound.RefreshTokenPort;
import kr.moadream.auth.domain.RefreshToken;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.ErrorResponseException;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MemberWithdrawalTest {

    private static final AuthFlowTest.MutableClock CLOCK = new AuthFlowTest.MutableClock();
    private static final SocialProfile YUNA = new SocialProfile("KAKAO", "7", "yuna@kakao.com", "유나");

    @TestBean
    Clock clock;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    SignupUseCase signup;

    @Autowired
    JoinMemberUseCase joinMember;

    @Autowired
    SocialLoginUseCase socialLogin;

    @Autowired
    SessionUseCase sessions;

    @Autowired
    WithdrawMemberUseCase withdrawMember;

    @Autowired
    LockMemberUseCase lockMember;

    @Autowired
    RefreshTokenPort refreshTokens;

    @Autowired
    TransactionTemplate transaction;

    static Clock clock() {
        return CLOCK;
    }

    @BeforeEach
    void setUp() {
        CLOCK.now = Instant.parse("2026-12-10T00:00:00Z");
        jdbc.update("TRUNCATE TABLE members CASCADE");
        jdbc.update("TRUNCATE TABLE terms CASCADE");
        jdbc.update("INSERT INTO terms VALUES ('TermsOfServ1', 'TERMS_OF_SERVICE', 1, '이용약관', '2026-12-20', true, now(), now()),"
                + " ('PrivacyCons1', 'PRIVACY_CONSENT', 1, '수집 동의', '2026-12-20', true, now(), now())");
    }

    @Test
    void 운영_설정에서는_로그인이_필요한_경로를_로그인_없이_열지_않는다() {
        for (String path : new String[] {"/v1/products/lookup?url=x", "/v1/auth/unknown", "/v1/members/me"}) {
            assertThat(mvc.get().uri(path))
                    .hasStatus(HttpStatus.UNAUTHORIZED)
                    .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        }
    }

    @Test
    void 탈퇴하면_개인정보와_계정_연결을_지우고_로그인을_모두_끊는다() {
        TokenPair thisDevice = joinAndLogin(YUNA);
        TokenPair otherDevice = socialLogin.login(YUNA).orElseThrow();
        TokenPair otherMember = joinAndLogin(new SocialProfile("NAVER", "8", null, "민수"));

        MvcTestResult result = withdraw(thisDevice.accessToken());

        assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(result.getResponse().getCookie(AuthCookies.ACCESS).getMaxAge()).isZero();
        assertThat(result.getResponse().getCookie(AuthCookies.REFRESH).getMaxAge()).isZero();
        assertThat(result.getResponse().getCookie(AuthCookies.REFRESH).getPath()).isEqualTo("/v1/auth");

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM members WHERE provider = 'KAKAO'");
        assertThat(row.get("name")).isEqualTo("탈퇴한 사용자");
        assertThat(row.get("email")).isNull();
        assertThat(row.get("provider_user_id")).isNull();
        assertThat(jdbc.queryForObject("SELECT withdrawn_at FROM members WHERE provider = 'KAKAO'", Instant.class))
                .isEqualTo(CLOCK.now);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE member_id = "
                + "(SELECT id FROM members WHERE provider = 'KAKAO')", Long.class)).isZero();
        assertThat(refresh(thisDevice.refreshToken())).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(refresh(otherDevice.refreshToken())).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(refresh(otherMember.refreshToken())).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(mvc.get().uri("/v1/members/me").cookie(new Cookie(AuthCookies.ACCESS, thisDevice.accessToken())))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
    }

    /** 토큰마다 바인드 파라미터를 쓰면 PostgreSQL 한도(65,535개)를 넘는다. */
    @Test
    void 연장_토큰이_아주_많아도_탈퇴하면_모두_지운다() {
        TokenPair tokens = joinAndLogin(YUNA);
        jdbc.update("INSERT INTO refresh_tokens (id, member_id, family_id, token_hash, expires_at, created_at, updated_at) "
                + "SELECT lpad(g::text, 12, '0'), member_id, family_id, md5(g::text) || md5(g::text), expires_at, now(), now() "
                + "FROM refresh_tokens, generate_series(1, 70000) g");

        assertThat(withdraw(tokens.accessToken())).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens", Long.class)).isZero();
    }

    @Test
    void 탈퇴한_뒤_같은_계정으로_로그인하면_새로_가입한다() {
        joinAndLogin(YUNA);
        withdrawMember.withdraw(memberId());

        assertThat(socialLogin.login(YUNA)).isEmpty();
        signup.signup(YUNA, "유나");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM member_terms_agreements a JOIN members m ON m.id = a.member_id "
                + "WHERE m.withdrawn_at IS NULL", Long.class)).isEqualTo(2);
    }

    @Test
    void 이미_탈퇴했으면_아무것도_바꾸지_않는다() {
        TokenPair tokens = joinAndLogin(YUNA);
        String memberId = memberId();
        withdrawMember.withdraw(memberId);
        Instant withdrawnAt = CLOCK.now;

        CLOCK.now = CLOCK.now.plusSeconds(60);
        assertThat(withdraw(tokens.accessToken())).hasStatus(HttpStatus.NO_CONTENT);

        assertThat(jdbc.queryForObject("SELECT withdrawn_at FROM members WHERE id = ?", Instant.class, memberId))
                .isEqualTo(withdrawnAt);
    }

    @Test
    void 없는_회원은_404다() {
        assertThatThrownBy(() -> withdrawMember.withdraw("Missing00000"))
                .isInstanceOfSatisfying(ErrorResponseException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(e.getBody().getProperties()).containsEntry("code", "MEMBER_NOT_FOUND");
                });
    }

    @Test
    void 로그인하지_않으면_탈퇴할_수_없다() {
        assertThat(mvc.delete().uri("/v1/members/me"))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void 연장이_끝나기_전에_탈퇴해도_연장으로_받은_토큰까지_지운다() throws Exception {
        joinAndLogin(YUNA);
        String memberId = memberId();
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            CompletableFuture<Void> refreshing = CompletableFuture.runAsync(() -> transaction.executeWithoutResult(s -> {
                lockMember.lockActive(memberId);
                locked.countDown();
                await(release);
                refreshTokens.save(RefreshToken.issue(memberId, "Family000001", "issued-while-withdrawing",
                        CLOCK.now.plus(SessionUseCase.REFRESH_TTL)));
            }), threads);
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
            CompletableFuture<Void> withdrawing = CompletableFuture.runAsync(() -> withdrawMember.withdraw(memberId),
                    threads);
            awaitLockWaiter();
            release.countDown();
            refreshing.get(5, TimeUnit.SECONDS);
            withdrawing.get(5, TimeUnit.SECONDS);
        } finally {
            threads.shutdown();
        }

        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens", Long.class)).isZero();
    }

    @Test
    void 탈퇴가_끝나기_전에_로그인하면_탈퇴를_기다렸다가_가입으로_보낸다() throws Exception {
        String memberId = joinMember.join("KAKAO", "7", "yuna@kakao.com", "유나", CLOCK.now);
        CountDownLatch withdrawn = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            CompletableFuture<Void> withdrawing = CompletableFuture.runAsync(() -> transaction.executeWithoutResult(s -> {
                withdrawMember.withdraw(memberId);
                withdrawn.countDown();
                await(release);
            }), threads);
            assertThat(withdrawn.await(5, TimeUnit.SECONDS)).isTrue();
            CompletableFuture<Optional<TokenPair>> loggingIn = CompletableFuture.supplyAsync(
                    () -> socialLogin.login(YUNA), threads);
            awaitLockWaiter();
            release.countDown();
            withdrawing.get(5, TimeUnit.SECONDS);

            assertThat(loggingIn.get(5, TimeUnit.SECONDS)).isEmpty();
        } finally {
            threads.shutdown();
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM refresh_tokens WHERE member_id = ?", Long.class,
                memberId)).isZero();
    }

    /** 다른 트랜잭션이 행 잠금을 기다리기 시작할 때까지 기다린다. */
    private void awaitLockWaiter() throws InterruptedException {
        for (int i = 0; i < 500; i++) {
            Long waiting = jdbc.queryForObject("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock' "
                    + "AND datname = current_database()", Long.class);
            if (waiting > 0) {
                return;
            }
            TimeUnit.MILLISECONDS.sleep(10);
        }
        throw new AssertionError("잠금을 기다리는 트랜잭션이 없다");
    }

    /** 가입 흐름(약관) 없이 회원을 만들고 로그인시킨다. */
    private TokenPair joinAndLogin(SocialProfile profile) {
        joinMember.join(profile.provider(), profile.providerUserId(), profile.email(), profile.name(), CLOCK.now);
        return socialLogin.login(profile).orElseThrow();
    }

    private String memberId() {
        return jdbc.queryForObject("SELECT id FROM members WHERE provider = 'KAKAO'", String.class);
    }

    private MvcTestResult withdraw(String accessToken) {
        return mvc.delete().uri("/v1/members/me").cookie(new Cookie(AuthCookies.ACCESS, accessToken)).exchange();
    }

    private MvcTestResult refresh(String refreshToken) {
        return mvc.post().uri("/v1/auth/refresh").cookie(new Cookie(AuthCookies.REFRESH, refreshToken)).exchange();
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
