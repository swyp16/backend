package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.outbound.AccessTokenPort;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.Policy;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.funding.adapter.inbound.web.OpenFundingResponse;
import kr.moadream.funding.application.port.inbound.ParticipationCodeInvalidException;
import kr.moadream.funding.application.port.inbound.ParticipationCodeLockedException;
import kr.moadream.funding.application.port.inbound.RequireFundingViewAccessQuery;
import kr.moadream.funding.application.port.inbound.SubmitParticipationCodeUseCase;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class FundingEntryIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");
    private static final LocalDate END_DATE = LocalDate.parse("2026-12-20");
    private static final String CODE_PATH = "/v1/fundings/participation-code";
    private static final MutableClock CLOCK = new MutableClock(NOW);

    @TestBean
    Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @LocalServerPort
    int port;

    @Autowired
    SubmitParticipationCodeUseCase codes;

    @Autowired
    RequireFundingViewAccessQuery access;

    @Autowired
    WithdrawMemberUseCase withdraw;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JoinMemberUseCase members;

    @Autowired
    AccountHolderLookupRecordPort lookups;

    @Autowired
    WishlistUseCase wishlist;

    @Autowired
    AccessTokenPort tokens;

    @Autowired
    JsonMapper json;

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private String owner;
    private String memberId;
    private OpenFundingResponse funding;

    @BeforeEach
    void setUp() throws Exception {
        CLOCK.set(NOW);
        owner = member("개설자");
        memberId = member("친구");
        funding = open("""
                {"lookupId":"%s","type":"SURPRISE","recipientName":"받는 친구","endDate":"%s",
                 "goalConfirmed":true,"goalAmount":2500,"items":[{"name":"선물","price":3000}]}
                """.formatted(lookup(), END_DATE));
    }

    @Test
    void 동시에_틀려도_오입력_횟수가_빠지지_않는다() throws Exception {
        int requests = Policy.PARTICIPATION_CODE_MAX_FAILURES + 3;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                Callable<String> submit = () -> {
                    start.await();
                    try {
                        codes.submit(memberId, "!", null);
                        return "OK";
                    } catch (ParticipationCodeInvalidException e) {
                        return "INVALID";
                    } catch (ParticipationCodeLockedException e) {
                        return "LOCKED";
                    }
                };
                results.add(pool.submit(submit));
            }
            start.countDown();
            List<String> outcomes = new ArrayList<>();
            for (Future<String> result : results) {
                outcomes.add(result.get());
            }

            // 한 줄로 서서 처리되므로 정책 횟수째에 잠기고, 그 뒤 요청은 횟수를 늘리지 않고 잠금으로 끝난다.
            Map<String, Long> counts = outcomes.stream()
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            assertThat(counts).containsExactlyInAnyOrderEntriesOf(Map.of(
                    "INVALID", (long) Policy.PARTICIPATION_CODE_MAX_FAILURES - 1,
                    "LOCKED", (long) requests - Policy.PARTICIPATION_CODE_MAX_FAILURES + 1));
            assertThat(storedFailureCount()).isEqualTo(Policy.PARTICIPATION_CODE_MAX_FAILURES);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void 틀린_기록은_오류를_돌려줘도_DB에_남고_잠금_시간이_지나면_풀린다() throws Exception {
        for (int i = 1; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            assertThatThrownBy(() -> codes.submit(memberId, "!", null))
                    .isInstanceOf(ParticipationCodeInvalidException.class);
        }
        assertThat(storedFailureCount()).isEqualTo(Policy.PARTICIPATION_CODE_MAX_FAILURES - 1);
        assertThatThrownBy(() -> codes.submit(memberId, "!", null))
                .isInstanceOf(ParticipationCodeLockedException.class);
        assertThat(jdbc.sql("SELECT locked_until FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(OffsetDateTime.class).single().toInstant())
                .isEqualTo(NOW.plus(Policy.PARTICIPATION_CODE_LOCK));

        CLOCK.set(NOW.plus(Policy.PARTICIPATION_CODE_LOCK).minusSeconds(1));
        assertThatThrownBy(() -> codes.submit(memberId, funding.participationCode(), null))
                .isInstanceOfSatisfying(ParticipationCodeLockedException.class,
                        locked -> assertThat(locked.remainingSeconds()).isEqualTo(1));
        HttpResponse<String> locked = submit(memberId, funding.participationCode(), null);
        assertThat(locked.statusCode()).isEqualTo(429);
        assertThat(locked.headers().firstValue("Retry-After")).contains("1");
        assertThat(json.readTree(locked.body()).path("remainingSeconds").asInt()).isEqualTo(1);

        CLOCK.set(NOW.plus(Policy.PARTICIPATION_CODE_LOCK));
        assertThat(codes.submit(memberId, funding.participationCode(), null).result()).isEqualTo(CodeEntryResult.DETAIL);
        assertThat(storedFailureCount()).isZero();
    }

    @Test
    void 잠금이_끝난_뒤_틀리면_DB의_횟수가_새_시도의_1번째다() {
        for (int i = 1; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            assertThatThrownBy(() -> codes.submit(memberId, "!", null))
                    .isInstanceOf(ParticipationCodeInvalidException.class);
        }
        assertThatThrownBy(() -> codes.submit(memberId, "!", null))
                .isInstanceOf(ParticipationCodeLockedException.class);

        CLOCK.set(NOW.plus(Policy.PARTICIPATION_CODE_LOCK));
        assertThatThrownBy(() -> codes.submit(memberId, "!", null))
                .isInstanceOf(ParticipationCodeInvalidException.class);

        assertThat(storedFailureCount()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT locked_until IS NULL FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(Boolean.class).single()).isTrue();
    }

    @Test
    void 친구_몰래_펀딩은_코드_인증_뒤_같은_공유_링크에서_바로_열린다() throws Exception {
        HttpResponse<String> anonymous = entry(null, funding);
        assertThat(anonymous.statusCode()).isEqualTo(401);

        String missingId = NanoId.generate();
        HttpResponse<String> missing = request(memberId, "/v1/fundings/" + missingId + "/entry", null);
        HttpResponse<String> hidden = entry(memberId, funding);

        assertThat(missing.statusCode()).isEqualTo(200);
        assertThat(hidden.statusCode()).isEqualTo(missing.statusCode());
        assertThat(hidden.headers().firstValue("Content-Type")).isEqualTo(missing.headers().firstValue("Content-Type"));
        assertThat(hidden.body()).isEqualTo(missing.body())
                .isEqualTo("{\"fundingId\":null,\"result\":\"CODE_REQUIRED\",\"role\":null,\"status\":null}");

        assertThatThrownBy(() -> access.requireViewAccess(memberId, missingId)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> access.requireViewAccess(memberId, funding.fundingId()))
                .isInstanceOf(NotFoundException.class);
        assertEntry(entry(owner, funding), funding, "DETAIL", "OWNER", "IN_PROGRESS");

        String code = funding.participationCode().toLowerCase(Locale.ROOT);
        assertEntry(submit(memberId, code, funding.fundingId()), funding, "DETAIL", "GUEST", "IN_PROGRESS");
        assertEntry(entry(memberId, funding), funding, "DETAIL", "GUEST", "IN_PROGRESS");
        assertEntry(submit(memberId, code, funding.fundingId()), funding, "DETAIL", "GUEST", "IN_PROGRESS");
        assertThat(accessCount(memberId, funding)).isEqualTo(1);
        assertThat(access.requireViewAccess(memberId, funding.fundingId())).isEqualTo(FundingRole.GUEST);
    }

    @Test
    void 내_위시_공유_링크는_바로_열리고_다른_펀딩_코드는_거절한다() throws Exception {
        String wishId = wishlist.add(owner, new WishItemCommand("선물", 3000L, "상점", "https://store.test/p", null)).id();
        OpenFundingResponse myWish = open("""
                {"lookupId":"%s","type":"MY_WISH","endDate":"%s","goalConfirmed":true,"wishItemIds":["%s"]}
                """.formatted(lookup(), END_DATE, wishId));
        assertEntry(entry(memberId, myWish), myWish, "DETAIL", "GUEST", "IN_PROGRESS");
        assertEntry(entry(owner, myWish), myWish, "DETAIL", "OWNER", "IN_PROGRESS");
        assertThat(access.requireViewAccess(memberId, myWish.fundingId())).isEqualTo(FundingRole.GUEST);
        assertThat(access.requireViewAccess(owner, funding.fundingId())).isEqualTo(FundingRole.OWNER);

        HttpResponse<String> wrong = submit(memberId, myWish.participationCode(), funding.fundingId());
        assertThat(wrong.statusCode()).isEqualTo(400);
        assertThat(json.readTree(wrong.body()).path("code").asText()).isEqualTo("PARTICIPATION_CODE_INVALID");
        assertThat(accessCount(memberId, funding)).isZero();
        assertThat(accessCount(memberId, myWish)).isZero();
    }

    @Test
    void 마감_시각부터_직접_코드_입력은_종료_안내이고_기존_권한은_종료_상세를_연다() throws Exception {
        assertEntry(submit(memberId, funding.participationCode(), funding.fundingId()),
                funding, "DETAIL", "GUEST", "IN_PROGRESS");
        Instant deadline = FundingProgressCalculator.deadlineAt(END_DATE);
        CLOCK.set(deadline.minusSeconds(1));
        assertEntry(entry(memberId, funding), funding, "DETAIL", "GUEST", "IN_PROGRESS");
        CLOCK.set(deadline);

        String newcomer = member("새 회원");
        assertEntry(submit(newcomer, funding.participationCode(), null), funding, "CLOSED", "GUEST", "FAILED");
        assertThat(accessCount(newcomer, funding)).isZero();
        assertThat(json.readTree(entry(newcomer, funding).body()).path("result").asText()).isEqualTo("CODE_REQUIRED");
        assertEntry(entry(memberId, funding), funding, "ENDED_DETAIL", "GUEST", "FAILED");
        assertEntry(entry(owner, funding), funding, "ENDED_DETAIL", "OWNER", "FAILED");
    }

    @Test
    void 탈퇴하면_오입력_기록과_열람_권한을_지운다() {
        codes.submit(memberId, funding.participationCode(), funding.fundingId());
        assertThatThrownBy(() -> codes.submit(memberId, "!", null))
                .isInstanceOf(ParticipationCodeInvalidException.class);

        withdraw.withdraw(memberId);

        assertThat(jdbc.sql("SELECT count(*) FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(Long.class).single()).isZero();
        assertThat(accessCount(memberId, funding)).isZero();
    }

    private String member(String name) {
        return members.join("KAKAO", UUID.randomUUID().toString(), null, name, Instant.now(clock));
    }

    private String lookup() {
        return lookups.saveVerified(new AccountHolderLookup(owner, "004", "1234567890", "예금주"));
    }

    private OpenFundingResponse open(String body) throws Exception {
        HttpResponse<String> response = request(owner, "/v1/fundings", body);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        OpenFundingResponse opened = json.readValue(response.body(), OpenFundingResponse.class);
        assertThat(opened.shareLink()).isEqualTo("/f/" + opened.fundingId());
        return opened;
    }

    private HttpResponse<String> entry(String member, OpenFundingResponse opened) throws Exception {
        String fundingId = opened.shareLink().substring("/f/".length());
        return request(member, "/v1/fundings/" + fundingId + "/entry", null);
    }

    private HttpResponse<String> submit(String member, String code, String linkFundingId) throws Exception {
        return request(member, CODE_PATH, json.writeValueAsString(new CodeSubmission(code, linkFundingId)));
    }

    private record CodeSubmission(String code, String fundingId) {
    }

    private HttpResponse<String> request(String member, String path, String body) throws Exception {
        Instant now = Instant.now(clock);
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(10));
        if (member != null) {
            request.header("Cookie", "AT=" + tokens.issue(member, now, now.plusSeconds(60)));
        }
        if (body != null) {
            request.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
        }
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private void assertEntry(HttpResponse<String> response, OpenFundingResponse opened,
            String result, String role, String status) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(json.readTree(response.body())).isEqualTo(json.valueToTree(Map.of(
                "fundingId", opened.fundingId(), "result", result, "role", role, "status", status)));
    }

    private long accessCount(String member, OpenFundingResponse opened) {
        return jdbc.sql("SELECT count(*) FROM funding_accesses WHERE member_id = ? AND funding_id = ?")
                .params(member, opened.fundingId()).query(Long.class).single();
    }

    private int storedFailureCount() {
        return jdbc.sql("SELECT failure_count FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(Integer.class).single();
    }
}
