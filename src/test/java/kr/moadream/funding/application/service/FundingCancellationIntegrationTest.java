package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.funding.application.port.inbound.CancelFundingUseCase;
import kr.moadream.funding.application.port.inbound.CancelFundingUseCase.Result;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Command;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Item;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FundingCancellationIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-12T16:00:00Z");
    private static final LocalDate END_DATE = LocalDate.parse("2026-12-20");
    /** 마감일 12/20 의 마감 시각(12/21 00:00 KST). */
    private static final Instant DEADLINE = Instant.parse("2026-12-20T15:00:00Z");

    private static final MutableClock CLOCK = new MutableClock(NOW);

    @TestBean
    Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Autowired
    JdbcClient jdbc;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JoinMemberUseCase members;

    @Autowired
    AccountHolderLookupRecordPort lookups;

    @Autowired
    OpenFundingUseCase opening;

    @Autowired
    CancelFundingUseCase cancellation;

    @Autowired
    WithdrawMemberUseCase withdrawal;

    private String owner;
    private String fundingId;

    @BeforeEach
    void setUp() {
        CLOCK.set(NOW);
        owner = member("개설자");
        fundingId = open(owner);
    }

    @Test
    void 개설자가_마감_전에_취소하면_상태와_취소_시각을_저장한다() {
        CLOCK.set(NOW.plusSeconds(60));

        assertThat(cancel(owner, fundingId)).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"fundingId":"%s","status":"CANCELED","canceledAt":"2026-12-12T16:01:00.000000Z"}
                """.formatted(fundingId));

        assertThat(funding()).containsEntry("status", "CANCELED");
        assertThat(canceledAt()).isEqualTo(OffsetDateTime.parse("2026-12-12T16:01:00Z"));
    }

    @Test
    void 이미_취소한_펀딩에_다시_보내면_처음_결과를_그대로_돌려준다() throws Exception {
        MvcTestResult first = cancel(owner, fundingId);
        assertThat(first).hasStatusOk();

        // 마감이 지난 뒤에 다시 보내도 취소 시각은 처음 그대로다.
        CLOCK.set(DEADLINE.plusSeconds(1));
        MvcTestResult retried = cancel(owner, fundingId);
        assertThat(retried).hasStatusOk();
        assertThat(retried.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo(first.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(canceledAt()).isEqualTo(OffsetDateTime.parse("2026-12-12T16:00:00Z"));
    }

    @Test
    void 동시에_취소해도_한_번만_처리하고_같은_결과를_돌려준다() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return cancellation.cancel(owner, fundingId);
            });
            var second = executor.submit(() -> {
                start.await();
                return cancellation.cancel(owner, fundingId);
            });
            start.countDown();
            Result canceled = first.get(10, TimeUnit.SECONDS);
            assertThat(second.get(10, TimeUnit.SECONDS)).isEqualTo(canceled);
        }
        assertThat(funding()).containsEntry("status", "CANCELED");
    }

    @Test
    void 마감_시각부터는_취소할_수_없고_직전까지는_된다() {
        CLOCK.set(DEADLINE);
        assertThat(cancel(owner, fundingId)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_CANCEL_NOT_ALLOWED");
        assertThat(funding()).containsEntry("status", "IN_PROGRESS");
        assertThat(canceledAt()).isNull();

        CLOCK.set(DEADLINE.minusMillis(1));
        assertThat(cancel(owner, fundingId)).hasStatusOk();
    }

    @Test
    void 달성이나_실패로_끝난_펀딩은_취소할_수_없다() {
        for (String ended : List.of("ACHIEVED", "FAILED")) {
            jdbc.sql("UPDATE fundings SET status = ? WHERE id = ?").param(ended).param(fundingId).update();
            assertThat(cancel(owner, fundingId)).hasStatus(409).bodyJson()
                    .extractingPath("$.code").isEqualTo("FUNDING_CANCEL_NOT_ALLOWED");
            assertThat(funding()).containsEntry("status", ended);
        }
    }

    @Test
    void 저장된_상태가_참여_마감이어도_취소할_수_있다() {
        // 참여 마감은 참여 내역으로 계산하는 상태다. 참여 내역으로 만드는 테스트는 참여 테이블(14-65)이 들어온 뒤에 더한다.
        jdbc.sql("UPDATE fundings SET status = 'PARTICIPATION_CLOSED' WHERE id = ?").param(fundingId).update();
        assertThat(cancel(owner, fundingId)).hasStatusOk();
        assertThat(funding()).containsEntry("status", "CANCELED");
    }

    @Test
    void 다른_회원의_펀딩과_없는_펀딩의_응답은_상태_Content_Type_본문_전체가_같다() throws Exception {
        String another = member("다른 회원");
        MvcTestResult missing = cancel(another, "NoSuchFund01");
        assertSameNotFound(cancel(another, fundingId), missing);
        assertThat(funding()).containsEntry("status", "IN_PROGRESS");

        // 취소할 수 없는 상태여도 개설자가 아니면 409가 아니라 없는 펀딩과 같다.
        CLOCK.set(DEADLINE);
        assertSameNotFound(cancel(another, fundingId), missing);
        CLOCK.set(NOW);
        assertThat(cancel(owner, fundingId)).hasStatusOk();
        assertSameNotFound(cancel(another, fundingId), missing);
    }

    @Test
    void 탈퇴한_개설자는_남은_토큰으로도_취소하지_못한다() {
        withdrawal.withdraw(owner);

        assertThat(cancel(owner, fundingId)).hasStatus(404).bodyJson()
                .extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(funding()).containsEntry("status", "IN_PROGRESS");
        assertThat(canceledAt()).isNull();
    }

    @Test
    void 로그인하지_않으면_401이다() {
        assertThat(mvc.post().uri("/v1/fundings/{id}/cancel", fundingId)).hasStatus(401);
    }

    private static void assertSameNotFound(MvcTestResult actual, MvcTestResult missing) throws Exception {
        assertThat(missing).hasStatus(404).bodyJson().isLenientlyEqualTo("""
                {"status":404,"title":"Not Found","detail":"리소스를 찾을 수 없습니다.","code":"NOT_FOUND"}""");
        assertThat(actual.getResponse().getStatus()).isEqualTo(missing.getResponse().getStatus());
        assertThat(actual.getResponse().getContentType()).isEqualTo(missing.getResponse().getContentType())
                .startsWith("application/problem+json");
        assertThat(actual.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo(missing.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private String member(String name) {
        return members.join("KAKAO", UUID.randomUUID().toString(), null, name, NOW);
    }

    private String open(String memberId) {
        String lookupId = lookups.saveVerified(new AccountHolderLookup(memberId, "004", "1234567890", "예금주"));
        return opening.open(memberId, new Command(lookupId, FundingType.SURPRISE, "친구", null,
                List.of(new Item("상품", 2000L, null, null, null)), null, true, END_DATE)).fundingId();
    }

    private MvcTestResult cancel(String memberId, String id) {
        return mvc.post().uri("/v1/fundings/{id}/cancel", id)
                .with(authentication(UsernamePasswordAuthenticationToken.authenticated(memberId, null, List.of())))
                .exchange();
    }

    private Map<String, Object> funding() {
        return jdbc.sql("SELECT * FROM fundings WHERE id = ?").param(fundingId).query().singleRow();
    }

    private OffsetDateTime canceledAt() {
        return jdbc.sql("SELECT canceled_at FROM fundings WHERE id = ?").param(fundingId)
                .query(OffsetDateTime.class).optional().orElse(null);
    }
}
