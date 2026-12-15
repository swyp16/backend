package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.doThrow;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.outbound.AccessTokenPort;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.funding.adapter.inbound.web.OpenFundingResponse;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.member.application.port.inbound.GetMemberQuery;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class FundingParticipationIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");
    private static final LocalDate END_DATE = LocalDate.parse("2026-12-20");
    private static final MutableClock CLOCK = new MutableClock(NOW);
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final long GOAL = 57_000L;

    @TestBean
    Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @LocalServerPort
    int port;

    @Autowired
    JoinMemberUseCase members;

    @Autowired
    AccountHolderLookupRecordPort lookups;

    @Autowired
    AccessTokenPort tokens;

    @Autowired
    JsonMapper json;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transactions;

    @MockitoSpyBean
    GetMemberQuery profiles;

    private String owner;
    private String guest;
    private OpenFundingResponse opened;

    @BeforeEach
    void openFundingOverHttp() throws Exception {
        CLOCK.set(NOW);
        owner = member("유나");
        guest = member("참여자");
        String lookupId = lookups.saveVerified(new AccountHolderLookup(owner, "004", "1234567890", "예금주"));
        HttpResponse<String> result = send(owner, "POST", "/v1/fundings", """
                {"lookupId":"%s","type":"SURPRISE","recipientName":"지윤 생일 선물","endDate":"%s",
                 "goalConfirmed":true,"goalAmount":%d,"items":[{"name":"선물","price":60000}]}
                """.formatted(lookupId, END_DATE, GOAL));
        assertThat(result.statusCode()).as(result.body()).isEqualTo(201);
        opened = json.readValue(result.body(), OpenFundingResponse.class);
    }

    @Test
    void 실제_입장부터_송금_알림까지_진행하고_조회는_금액을_예약하지_않는다() throws Exception {
        HttpResponse<String> hidden = send(guest, "GET", entryPath(), null);
        assertThat(json.readTree(hidden.body()).path("result").asText()).isEqualTo("CODE_REQUIRED");
        enter(guest);
        assertThat(json.readTree(send(guest, "GET", entryPath(), null).body()).path("result").asText())
                .isEqualTo("DETAIL");

        assertThat(read(guest, "/amount-limit").path("availableAmount").asLong()).isEqualTo(GOAL);
        JsonNode guide = read(guest, "/transfer-guide?amount=20000");
        assertThat(guide.path("bankCode").asText()).isEqualTo("004");
        assertThat(guide.path("bankName").asText()).isEqualTo("KB국민은행");
        assertThat(guide.path("accountNumber").asText()).isEqualTo("1234567890");
        assertThat(guide.path("holderName").asText()).isEqualTo("예금주");
        assertThat(guide.path("amount").asLong()).isEqualTo(20_000);
        assertRows(0, 0);

        HttpResponse<String> response = send(guest, "POST", participationPath(), """
                {"amount":20000,"message":"생일 축하해요"}
                """);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        JsonNode receipt = json.readTree(response.body());
        assertThat(receipt.path("ownerName").asText()).isEqualTo("유나");
        assertThat(receipt.path("notifiedAmount").asLong()).isEqualTo(20_000);
        assertThat(receipt.path("depositStatus").asText()).isEqualTo("PENDING");
        assertThat(receipt.path("notifiedAt").asText()).isEqualTo("2026-12-10T03:00:00.000000Z");
        assertThat(receipt.path("messageWritten").asBoolean()).isTrue();
        assertRows(1, 20_000);
        assertThat(read(guest, "/amount-limit").path("availableAmount").asLong()).isEqualTo(37_000);
    }

    @Test
    void 권한_없는_요청은_없는_펀딩과_같고_개설자는_참여할_수_없다() throws Exception {
        String unknown = "/v1/fundings/" + NanoId.generate() + "/participations";
        for (String suffix : List.of("/amount-limit", "/transfer-guide?amount=20000", "")) {
            String method = suffix.isEmpty() ? "POST" : "GET";
            String body = suffix.isEmpty() ? amountBody(20_000) : null;
            HttpResponse<String> denied = send(guest, method, participationPath() + suffix, body);
            HttpResponse<String> missing = send(guest, method, unknown + suffix, body);
            assertError(denied, 404, "NOT_FOUND");
            assertThat(denied.body()).isEqualTo(missing.body());
            assertThat(denied.headers().firstValue("Content-Type")).isEqualTo(missing.headers().firstValue("Content-Type"));
            assertError(send(owner, method, participationPath() + suffix, body),
                    409, "OWN_FUNDING_PARTICIPATION_NOT_ALLOWED");
        }
        assertRows(0, 0);
    }

    @Test
    void 남은_금액_초과_시_E02_2에_새_한도를_돌려준다() throws Exception {
        enter(guest);
        assertError(send(guest, "GET", participationPath() + "/transfer-guide?amount=0", null),
                400, "BAD_REQUEST");
        assertError(send(guest, "GET", participationPath() + "/transfer-guide?amount=57001", null),
                409, "PARTICIPATION_AMOUNT_EXCEEDED");
        assertThat(assertError(notify(guest, GOAL + 1), 409, "PARTICIPATION_AMOUNT_EXCEEDED")
                .path("availableAmount").asLong()).isEqualTo(GOAL);
        assertRows(0, 0);
    }

    @Test
    void 합계가_참여를_마감해도_같은_회원의_재요청은_기존_알림을_돌려준다() throws Exception {
        enter(guest);
        HttpResponse<String> first = notify(guest, GOAL);
        assertThat(first.statusCode()).as(first.body()).isEqualTo(201);
        JsonNode saved = json.readTree(first.body());
        JsonNode duplicate = assertError(notify(guest, 1), 409, "PARTICIPATION_ALREADY_NOTIFIED");
        assertThat(duplicate.path("participationId")).isEqualTo(saved.path("participationId"));
        assertThat(duplicate.path("notifiedAt")).isEqualTo(saved.path("notifiedAt"));
        assertThat(duplicate.path("notifiedAmount").asLong()).isEqualTo(GOAL);
        assertThat(duplicate.path("depositStatus").asText()).isEqualTo("PENDING");
        assertThat(json.readTree(send(guest, "GET", entryPath(), null).body()).path("result").asText())
                .isEqualTo("PARTICIPATION_CLOSED");
        assertRows(1, GOAL);
    }

    @Test
    void 같은_회원의_동시_요청은_한_건만_저장한다() throws Exception {
        enter(guest);
        List<HttpResponse<String>> replies = race(noticeRequest(guest, 30_000), noticeRequest(guest, 30_000));
        assertThat(replies).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(201, 409);
        assertError(replies.stream().filter(reply -> reply.statusCode() == 409).findFirst().orElseThrow(),
                409, "PARTICIPATION_ALREADY_NOTIFIED");
        assertRows(1, 30_000);
    }

    @Test
    void 서로_다른_회원의_동시_요청도_목표를_넘기지_않는다() throws Exception {
        String other = member("다른 참여자");
        enter(guest);
        enter(other);
        List<HttpResponse<String>> replies = race(noticeRequest(guest, 30_000), noticeRequest(other, 30_000));
        assertThat(replies).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(201, 409);
        HttpResponse<String> failed = replies.stream().filter(reply -> reply.statusCode() == 409).findFirst().orElseThrow();
        assertThat(assertError(failed, 409, "PARTICIPATION_AMOUNT_EXCEEDED").path("availableAmount").asLong())
                .isEqualTo(27_000);
        assertRows(1, 30_000);
    }

    @Test
    void insert를_보낸_후_응답_준비가_실패하면_참여가_롤백된다() throws Exception {
        enter(guest);
        doThrow(new IllegalStateException("receipt lookup failed")).when(profiles).displayName(owner);
        assertError(notify(guest, GOAL), 500, "INTERNAL_SERVER_ERROR");
        assertRows(0, 0);
        assertThat(read(guest, "/amount-limit").path("availableAmount").asLong()).isEqualTo(GOAL);
    }

    @Test
    void 실제_참여가_한도를_채우면_연장이_불가능하다() throws Exception {
        enter(guest);
        assertThat(notify(guest, GOAL).statusCode()).isEqualTo(201);
        assertError(send(owner, "POST", fundingPath() + "/extension", extensionBody()),
                409, "FUNDING_EXTEND_NOT_ALLOWED");
        assertRows(1, GOAL);
    }

    @Test
    void 연장과_참여가_경합해도_잠금_순서대로_검사한다() throws Exception {
        enter(guest);
        List<HttpResponse<String>> result = race(noticeRequest(guest, GOAL),
                request(owner, "POST", fundingPath() + "/extension", extensionBody()));
        assertThat(result.getFirst().statusCode()).as(result.getFirst().body()).isEqualTo(201);
        HttpResponse<String> extension = result.getLast();
        if (extension.statusCode() == 409) {
            assertError(extension, 409, "FUNDING_EXTEND_NOT_ALLOWED");
            assertThat(extensionCount()).isZero();
        } else {
            assertThat(extension.statusCode()).as(extension.body()).isEqualTo(200);
            assertThat(extensionCount()).isEqualTo(1);
        }
        assertRows(1, GOAL);
    }

    @Test
    void 취소와_참여가_경합하면_취소가_먼저_처리된_경우_알림을_거절한다() throws Exception {
        enter(guest);
        List<HttpResponse<String>> result = race(noticeRequest(guest, GOAL),
                request(owner, "POST", fundingPath() + "/cancel", null));
        assertThat(result.getLast().statusCode()).as(result.getLast().body()).isEqualTo(200);
        HttpResponse<String> notice = result.getFirst();
        if (notice.statusCode() == 201) {
            assertRows(1, GOAL);
        } else {
            assertError(notice, 409, "FUNDING_PARTICIPATION_NOT_ALLOWED");
            assertRows(0, 0);
        }
        assertThat(json.readTree(send(guest, "GET", entryPath(), null).body()).path("status").asText())
                .isEqualTo("CANCELED");
    }

    @Test
    void 마감_직전에는_저장할_수_있고_마감부터_참여와_취소가_불가능하다() throws Exception {
        String other = member("참여 예정자");
        enter(guest);
        enter(other);
        Instant deadline = FundingProgressCalculator.deadlineAt(END_DATE);
        CLOCK.set(deadline.minusSeconds(1));
        assertThat(notify(guest, GOAL).statusCode()).isEqualTo(201);
        CLOCK.set(deadline);
        assertError(notify(other, 1), 409, "FUNDING_PARTICIPATION_NOT_ALLOWED");
        assertError(send(other, "GET", participationPath() + "/transfer-guide?amount=1", null),
                409, "FUNDING_PARTICIPATION_NOT_ALLOWED");
        assertError(send(owner, "POST", fundingPath() + "/cancel", null), 409, "FUNDING_CANCEL_NOT_ALLOWED");
        assertRows(1, GOAL);
    }

    @Test
    void 메시지만_남긴_회원은_기존_행과_메시지를_보존하며_송금할_수_있다() throws Exception {
        enter(guest);
        String participationId = NanoId.generate();
        jdbc.sql("""
                INSERT INTO funding_participations
                    (id, funding_id, member_id, notified_amount, deposit_status, message, created_at, updated_at)
                VALUES (?, ?, ?, 0, 'MESSAGE_ONLY', '기존 메시지', ?, ?)
                """).params(participationId, opened.fundingId(), guest, NOW.atOffset(ZoneOffset.UTC),
                        NOW.atOffset(ZoneOffset.UTC)).update();
        assertThat(read(guest, "/amount-limit").path("availableAmount").asLong()).isEqualTo(GOAL);
        HttpResponse<String> response = send(guest, "POST", participationPath(), """
                {"amount":20000,"message":"새 메시지"}
                """);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        assertThat(json.readTree(response.body()).path("participationId").asText()).isEqualTo(participationId);
        assertThat(jdbc.sql("SELECT message FROM funding_participations WHERE id = ?").param(participationId)
                .query(String.class).single()).isEqualTo("기존 메시지");
        assertRows(1, 20_000);
    }

    @Test
    void 확인_완료는_한도를_차지하고_미입금은_한도에서_빠지지만_재신고할_수_없다() throws Exception {
        String other = member("미입금 참여자");
        String newcomer = member("신규 참여자");
        enter(guest);
        enter(other);
        enter(newcomer);
        assertThat(notify(guest, 20_000).statusCode()).isEqualTo(201);
        assertThat(notify(other, 30_000).statusCode()).isEqualTo(201);
        jdbc.sql("UPDATE funding_participations SET deposit_status = 'CONFIRMED' WHERE funding_id = ? AND member_id = ?")
                .params(opened.fundingId(), guest).update();
        jdbc.sql("UPDATE funding_participations SET deposit_status = 'UNPAID' WHERE funding_id = ? AND member_id = ?")
                .params(opened.fundingId(), other).update();

        assertThat(read(newcomer, "/amount-limit").path("availableAmount").asLong()).isEqualTo(37_000);
        assertThat(assertError(notify(guest, 1), 409, "PARTICIPATION_ALREADY_NOTIFIED")
                .path("depositStatus").asText()).isEqualTo("CONFIRMED");
        assertError(notify(other, 1), 409, "PARTICIPATION_RENOTIFICATION_NOT_ALLOWED");
        assertRows(2, 20_000);
    }

    private List<HttpResponse<String>> race(HttpRequest first, HttpRequest second) throws Exception {
        // 테스트 트랜잭션이 펀딩 행을 잡고 두 개의 HTTP 트랜잭션이 모두 락을 기다리는 것을 확인한 뒤 해제한다.
        List<CompletableFuture<HttpResponse<String>>> pending = transactions.execute(ignored -> {
            jdbc.sql("SELECT id FROM fundings WHERE id = ? FOR UPDATE").param(opened.fundingId())
                    .query(String.class).single();
            List<CompletableFuture<HttpResponse<String>>> requests = List.of(
                    HTTP.sendAsync(first, HttpResponse.BodyHandlers.ofString()),
                    HTTP.sendAsync(second, HttpResponse.BodyHandlers.ofString()));
            await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                    assertThat(jdbc.sql("""
                            SELECT count(*) FROM pg_stat_activity
                            WHERE datname = current_database() AND wait_event_type = 'Lock'
                            """).query(Long.class).single()).isGreaterThanOrEqualTo(2));
            return requests;
        });
        return List.of(pending.getFirst().get(20, TimeUnit.SECONDS), pending.getLast().get(20, TimeUnit.SECONDS));
    }

    private long extensionCount() {
        return jdbc.sql("SELECT extension_count FROM fundings WHERE id = ?").param(opened.fundingId())
                .query(Long.class).single();
    }

    private void assertRows(long count, long sum) {
        assertThat(jdbc.sql("SELECT count(*) FROM funding_participations WHERE funding_id = ?")
                .param(opened.fundingId()).query(Long.class).single()).isEqualTo(count);
        assertThat(jdbc.sql("""
                SELECT coalesce(sum(notified_amount), 0) FROM funding_participations
                WHERE funding_id = ? AND deposit_status IN ('PENDING', 'CONFIRMED')
                """).param(opened.fundingId()).query(Long.class).single()).isEqualTo(sum);
    }

    private JsonNode assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        JsonNode body = json.readTree(response.body());
        assertThat(body.path("code").asText()).isEqualTo(code);
        return body;
    }

    private JsonNode read(String member, String suffix) throws Exception {
        HttpResponse<String> response = send(member, "GET", participationPath() + suffix, null);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json.readTree(response.body());
    }

    private String member(String name) {
        return members.join("KAKAO", UUID.randomUUID().toString(), null, name, Instant.now(clock));
    }

    private void enter(String member) throws Exception {
        HttpResponse<String> response = send(member, "POST", "/v1/fundings/participation-code",
                """
                {"code":"%s","fundingId":"%s"}
                """.formatted(opened.participationCode(), opened.fundingId()));
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    }

    private String fundingPath() {
        return "/v1/fundings/" + opened.fundingId();
    }

    private String participationPath() {
        return fundingPath() + "/participations";
    }

    private String entryPath() {
        return "/v1/fundings/" + opened.shareLink().substring("/f/".length()) + "/entry";
    }

    private String extensionBody() {
        return "{\"endDate\":\"%s\"}".formatted(END_DATE);
    }

    private HttpResponse<String> notify(String member, long amount) throws Exception {
        return HTTP.send(noticeRequest(member, amount), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest noticeRequest(String member, long amount) {
        return request(member, "POST", participationPath(), amountBody(amount));
    }

    private static String amountBody(long amount) {
        return "{\"amount\":%d}".formatted(amount);
    }

    private HttpResponse<String> send(String member, String method, String path, String body) throws Exception {
        return HTTP.send(request(member, method, path, body), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String member, String method, String path, String body) {
        Instant now = Instant.now(clock);
        HttpRequest.Builder result = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(30))
                .header("Cookie", "AT=" + tokens.issue(member, now, now.plusSeconds(60)));
        if (body == null) {
            return result.method(method, HttpRequest.BodyPublishers.noBody()).build();
        }
        return result.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
    }
}
