package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.ExtendFundingUseCase;
import kr.moadream.funding.application.port.inbound.ExtendFundingUseCase.Result;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FundingExtensionIntegrationTest {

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
    ExtendFundingUseCase extension;

    @Autowired
    WithdrawMemberUseCase withdrawal;

    private String owner;
    private String fundingId;

    @BeforeEach
    void setUp() {
        CLOCK.set(NOW);
        owner = member("개설자");
        fundingId = open(owner, END_DATE);
    }

    @Test
    void 개설자가_연장하면_마감일과_마감_시각이_7일_늘고_횟수가_줄어든다() {
        assertThat(extend(owner, fundingId, END_DATE)).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"fundingId":"%s","previousEndDate":"2026-12-20","endDate":"2026-12-27","remainingExtensionCount":2}
                """.formatted(fundingId));

        assertThat(funding()).containsEntry("status", "IN_PROGRESS").containsEntry("extension_count", 1);
        assertThat(funding().get("end_date").toString()).isEqualTo("2026-12-27");
        assertThat(deadlineAt()).isEqualTo(OffsetDateTime.parse("2026-12-27T15:00:00Z"));
    }

    @Test
    void 같은_마감일로_다시_보내면_한_번만_늘리고_같은_응답을_돌려준다() throws Exception {
        MvcTestResult first = extend(owner, fundingId, END_DATE);
        MvcTestResult retried = extend(owner, fundingId, END_DATE);

        assertThat(retried).hasStatusOk();
        assertThat(retried.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo(first.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(funding()).containsEntry("extension_count", 1);
    }

    @Test
    void 동시에_연장해도_한_번만_늘어난다() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return extension.extend(owner, fundingId, END_DATE);
            });
            var second = executor.submit(() -> {
                start.await();
                return extension.extend(owner, fundingId, END_DATE);
            });
            start.countDown();
            Result extended = first.get(10, TimeUnit.SECONDS);
            assertThat(second.get(10, TimeUnit.SECONDS)).isEqualTo(extended);
        }
        assertThat(funding()).containsEntry("extension_count", 1);
        assertThat(funding().get("end_date").toString()).isEqualTo("2026-12-27");
    }

    @Test
    void 세_번까지_연장하고_네_번째는_409다() {
        LocalDate endDate = END_DATE;
        for (int remaining = Policy.FUNDING_EXTENSION_MAX_COUNT - 1; remaining >= 0; remaining--) {
            assertThat(extend(owner, fundingId, endDate)).hasStatusOk().bodyJson()
                    .extractingPath("$.remainingExtensionCount").isEqualTo(remaining);
            endDate = endDate.plus(Policy.FUNDING_EXTENSION_PERIOD);
        }
        assertThat(extend(owner, fundingId, endDate)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_LIMIT_EXCEEDED");
        assertThat(funding()).containsEntry("extension_count", 3);
        assertThat(funding().get("end_date").toString()).isEqualTo("2027-01-10");
    }

    @Test
    void 연장한_마감일이_개설일부터_최대_기간을_넘으면_409다() {
        // 개설일은 KST 2026-12-13 이라 최대 마감일은 2027-06-13 이다.
        LocalDate maxEndDate = LocalDate.parse("2027-06-13");
        String longest = open(owner, maxEndDate);
        assertThat(extend(owner, longest, maxEndDate)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_PERIOD_EXCEEDED");

        String almost = open(owner, maxEndDate.minusDays(7));
        assertThat(extend(owner, almost, maxEndDate.minusDays(7))).hasStatusOk().bodyJson()
                .extractingPath("$.endDate").isEqualTo("2027-06-13");
        assertThat(extend(owner, almost, maxEndDate)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_PERIOD_EXCEEDED");
    }

    @Test
    void 보낸_마감일이_지금_마감일과_다르면_409다() {
        assertThat(extend(owner, fundingId, END_DATE.minusDays(1))).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_NOT_ALLOWED");
        // 한 번도 연장하지 않은 펀딩은 7일 전 날짜를 보내도 재시도로 보지 않는다.
        assertThat(extend(owner, fundingId, END_DATE.minusDays(7))).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_NOT_ALLOWED");
        assertThat(funding()).containsEntry("extension_count", 0);
    }

    @Test
    void 범위를_벗어난_마감일을_보내도_500이_아니라_409다() {
        assertThat(extend(owner, fundingId, LocalDate.MAX)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_NOT_ALLOWED");
        assertThat(extend(owner, fundingId, END_DATE)).hasStatusOk();
        // 연장한 뒤에는 재시도인지 보는 비교도 거친다.
        assertThat(extend(owner, fundingId, LocalDate.MAX)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_NOT_ALLOWED");
        assertThat(funding()).containsEntry("extension_count", 1);
    }

    @Test
    void 연장을_두_번_한_뒤_첫_마감일로_다시_보내면_409다() {
        assertThat(extend(owner, fundingId, END_DATE)).hasStatusOk();
        assertThat(extend(owner, fundingId, END_DATE.plusDays(7))).hasStatusOk();
        assertThat(extend(owner, fundingId, END_DATE)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_NOT_ALLOWED");
        assertThat(funding()).containsEntry("extension_count", 2);
    }

    @Test
    void 마감_시각부터는_연장할_수_없고_직전까지는_된다() {
        CLOCK.set(DEADLINE);
        assertThat(extend(owner, fundingId, END_DATE)).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_NOT_ALLOWED");
        assertThat(funding()).containsEntry("extension_count", 0);

        CLOCK.set(DEADLINE.minusMillis(1));
        assertThat(extend(owner, fundingId, END_DATE)).hasStatusOk();
    }

    @Test
    void 끝난_펀딩은_연장할_수_없다() {
        // 참여 마감은 참여 내역으로 계산하는 상태라 참여 테이블(14-65)이 들어온 뒤에 테스트한다.
        for (String status : List.of("ACHIEVED", "FAILED", "CANCELED")) {
            jdbc.sql("UPDATE fundings SET status = ? WHERE id = ?").param(status).param(fundingId).update();
            assertThat(extend(owner, fundingId, END_DATE)).hasStatus(409).bodyJson()
                    .extractingPath("$.code").isEqualTo("FUNDING_EXTEND_NOT_ALLOWED");
        }
        assertThat(funding()).containsEntry("extension_count", 0);
    }

    @Test
    void 다른_회원의_펀딩과_없는_펀딩의_응답은_상태_Content_Type_본문_전체가_같다() throws Exception {
        String another = member("다른 회원");
        MvcTestResult missing = extend(another, "NoSuchFund01", END_DATE);
        assertSameNotFound(extend(another, fundingId, END_DATE), missing);
        assertThat(funding()).containsEntry("extension_count", 0);

        // 연장할 수 없는 상태여도 개설자가 아니면 409가 아니라 없는 펀딩과 같다.
        CLOCK.set(DEADLINE);
        assertSameNotFound(extend(another, fundingId, END_DATE), missing);
        assertSameNotFound(extend(another, fundingId, END_DATE.minusDays(1)), missing);
    }

    @Test
    void 탈퇴한_개설자는_남은_토큰으로도_연장하지_못한다() {
        withdrawal.withdraw(owner);

        assertThat(extend(owner, fundingId, END_DATE)).hasStatus(404).bodyJson()
                .extractingPath("$.code").isEqualTo("MEMBER_NOT_FOUND");
        assertThat(funding()).containsEntry("extension_count", 0);
    }

    @Test
    void 로그인하지_않으면_401이고_마감일이_없으면_400이다() {
        assertThat(mvc.post().uri("/v1/fundings/{id}/extension", fundingId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"endDate\":\"2026-12-20\"}")).hasStatus(401);
        assertThat(mvc.post().uri("/v1/fundings/{id}/extension", fundingId)
                .contentType(MediaType.APPLICATION_JSON).content("{}")
                .with(authentication(UsernamePasswordAuthenticationToken.authenticated(owner, null, List.of()))))
                .hasStatus(400);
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

    private String open(String memberId, LocalDate endDate) {
        String lookupId = lookups.saveVerified(new AccountHolderLookup(memberId, "004", "1234567890", "예금주"));
        return opening.open(memberId, new Command(lookupId, FundingType.SURPRISE, "친구", null,
                List.of(new Item("상품", 2000L, null, null, null)), null, true, endDate)).fundingId();
    }

    private MvcTestResult extend(String memberId, String id, LocalDate endDate) {
        return mvc.post().uri("/v1/fundings/{id}/extension", id)
                .contentType(MediaType.APPLICATION_JSON).content("{\"endDate\":\"%s\"}".formatted(endDate))
                .with(authentication(UsernamePasswordAuthenticationToken.authenticated(memberId, null, List.of())))
                .exchange();
    }

    private Map<String, Object> funding() {
        return jdbc.sql("SELECT * FROM fundings WHERE id = ?").param(fundingId).query().singleRow();
    }

    private OffsetDateTime deadlineAt() {
        return jdbc.sql("SELECT deadline_at FROM fundings WHERE id = ?").param(fundingId)
                .query(OffsetDateTime.class).single();
    }
}
