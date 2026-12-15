package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.outbound.AccessTokenPort;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.funding.adapter.inbound.web.OpenFundingResponse;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.domain.AccountHolderLookup;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class FundingDetailIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");
    private static final LocalDate END_DATE = LocalDate.parse("2026-12-20");
    private static final long GOAL = 189_000;
    private static final MutableClock CLOCK = new MutableClock(NOW);
    private static final HttpClient HTTP = HttpClient.newHttpClient();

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

    @MockitoSpyBean
    FundingParticipationPort participations;

    private String owner;
    private String guest;

    @BeforeEach
    void setUp() {
        CLOCK.set(NOW);
        owner = member("유나");
        guest = member("다인");
    }

    @Test
    void 없는_펀딩과_미인증_비공개_펀딩은_같은_404이고_비로그인은_401이다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        HttpResponse<String> privateFunding = request(guest, "GET", detailPath(opened), null);
        HttpResponse<String> missing = request(guest, "GET", "/v1/fundings/" + NanoId.generate(), null);
        assertThat(privateFunding.statusCode()).isEqualTo(404);
        assertThat(missing.statusCode()).isEqualTo(privateFunding.statusCode());
        assertThat(json.readTree(privateFunding.body()).path("code").stringValue()).isEqualTo("NOT_FOUND");
        assertThat(privateFunding.body()).isEqualTo(missing.body());
        assertThat(privateFunding.headers().firstValue("Content-Type")).isEqualTo(missing.headers().firstValue("Content-Type"));
        assertThat(privateFunding.body()).doesNotContain("유나", "지윤", "1234567890");
        assertThat(request(null, "GET", detailPath(opened), null).statusCode()).isEqualTo(401);

        JsonNode ownerDetail = detail(owner, opened);
        assertThat(ownerDetail.path("role").stringValue()).isEqualTo("OWNER");
        assertThat(ownerDetail.path("canParticipate").asBoolean()).isFalse();
        assertThat(ownerDetail.path("canWriteMessage").asBoolean()).isFalse();
    }

    @Test
    void 내_위시_펀딩은_코드_없이_열리며_상품은_개설_순서와_스냅샷을_유지한다() throws Exception {
        String camera = wish("""
                {"name":"35mm 카메라","price":149000,"storeName":"필름하우스",
                 "url":"https://example.com/camera","imageKey":"products/camera.jpg"}
                """);
        String film = wish("""
                {"name":"필름 3롤","price":40000,"storeName":"포토마켓","url":"https://example.com/film"}
                """);
        OpenFundingResponse opened = open("""
                {"lookupId":"%s","type":"MY_WISH","endDate":"%s","goalConfirmed":true,
                 "goalAmount":200000,"wishItemIds":["%s","%s"]}
                """.formatted(lookup(), END_DATE, film, camera));
        JsonNode before = detail(guest, opened);
        assertThat(before.path("type").stringValue()).isEqualTo("MY_WISH");
        assertThat(before.path("fundingName").stringValue()).isEqualTo("필름 3롤");
        assertThat(before.path("ownerName").stringValue()).isEqualTo("유나");
        assertThat(before.path("recipientName").stringValue()).isEqualTo("유나");
        assertThat(before.path("role").stringValue()).isEqualTo("GUEST");
        assertThat(before.path("itemCount").asInt()).isEqualTo(2);
        amount(before, "itemTotalAmount", GOAL);
        amount(before, "goalAmount", 200_000);
        JsonNode items = before.path("items");
        assertThat(items.get(0).path("name").stringValue()).isEqualTo("필름 3롤");
        assertThat(items.get(0).path("imageUrl").isNull()).isTrue();
        assertThat(items.get(1).path("name").stringValue()).isEqualTo("35mm 카메라");
        assertThat(items.get(1).path("storeName").stringValue()).isEqualTo("필름하우스");
        assertThat(items.get(1).path("url").stringValue()).isEqualTo("https://example.com/camera");
        assertThat(items.get(1).path("imageUrl").stringValue()).endsWith("/products/camera.jpg");
        amount(items.get(1), "price", 149_000);

        String newWish = wish("""
                {"name":"35mm 카메라","price":9999,"storeName":"다른 가게"}
                """);
        HttpResponse<String> changed = request(owner, "PUT", "/v1/wish/items/" + newWish,
                """
                {"name":"바뀐 상품","price":5000}
                """);
        assertThat(changed.statusCode()).as(changed.body()).isEqualTo(200);
        assertThat(detail(guest, opened).path("items")).isEqualTo(items);
    }

    @Test
    void 실제_공유_링크에서_송금_알림까지_진행한_뒤_상세에_본인_참여가_반영된다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        String entry = "/v1/fundings/" + opened.shareLink().substring("/f/".length()) + "/entry";
        assertThat(ok(request(guest, "GET", entry, null)).path("result").stringValue()).isEqualTo("CODE_REQUIRED");
        grant(guest, opened);
        assertThat(ok(request(guest, "GET", entry, null)).path("result").stringValue()).isEqualTo("DETAIL");

        JsonNode before = detail(guest, opened);
        assertThat(before.path("fundingId").stringValue()).isEqualTo(opened.fundingId());
        assertThat(before.path("recipientName").stringValue()).isEqualTo("지윤");
        assertThat(before.path("endDate").stringValue()).isEqualTo(END_DATE.toString());
        assertThat(before.path("daysLeft").asLong()).isEqualTo(10);
        assertThat(before.path("myParticipation").isNull()).isTrue();
        assertThat(before.path("canParticipate").asBoolean()).isTrue();
        assertThat(before.path("canWriteMessage").asBoolean()).isTrue();
        assertThat(before.path("canDeleteMessage").asBoolean()).isFalse();
        amount(before, "pendingAmount", 0);
        amount(before, "availableAmount", GOAL);
        amount(before, "participantCount", 0);

        String path = detailPath(opened) + "/participations";
        amount(ok(request(guest, "GET", path + "/amount-limit", null)), "availableAmount", GOAL);
        JsonNode guide = ok(request(guest, "GET", path + "/transfer-guide?amount=20000", null));
        assertThat(guide.path("accountNumber").stringValue()).isEqualTo("1234567890");
        JsonNode receipt = notify(guest, opened, 20_000, "지윤아 축하해");
        JsonNode after = detail(guest, opened);
        assertThat(after.path("status").stringValue()).isEqualTo("IN_PROGRESS");
        amount(after, "pendingAmount", 20_000);
        amount(after, "availableAmount", 169_000);
        amount(after, "participantCount", 1);
        JsonNode mine = after.path("myParticipation");
        assertThat(mine.path("participationId")).isEqualTo(receipt.path("participationId"));
        assertThat(mine.path("depositStatus").stringValue()).isEqualTo("PENDING");
        assertThat(mine.path("notifiedAt")).isEqualTo(receipt.path("notifiedAt"));
        assertThat(mine.path("participatedAt")).isEqualTo(mine.path("notifiedAt"));
        assertThat(mine.path("message").stringValue()).isEqualTo("지윤아 축하해");
        amount(mine, "notifiedAmount", 20_000);
        assertThat(after.path("canParticipate").asBoolean()).isFalse();
        assertThat(after.path("canWriteMessage").asBoolean()).isFalse();
        assertThat(after.path("canDeleteMessage").asBoolean()).isTrue();

        JsonNode fromOwner = detail(owner, opened);
        assertThat(fromOwner.path("myParticipation").isNull()).isTrue();
        assertThat(fromOwner.toString()).doesNotContain("지윤아 축하해", "PENDING", "notifiedAmount");
    }

    @Test
    void 화면_예시의_금액과_인원만_집계하고_다른_회원의_개별_참여는_노출하지_않는다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        row(opened, member("한소연"), 40_000, "CONFIRMED", "비공개 메시지 1");
        row(opened, member("박다온"), 47_000, "CONFIRMED", null);
        row(opened, member("최다인"), 45_000, "PENDING", "비공개 메시지 2");
        row(opened, member("안보임"), 30_000, "UNPAID", null);
        row(opened, member("메시지"), 0, "MESSAGE_ONLY", "비공개 메시지 3");

        JsonNode detail = detail(guest, opened);
        amount(detail, "goalAmount", 189_000);
        amount(detail, "confirmedAmount", 87_000);
        amount(detail, "pendingAmount", 45_000);
        amount(detail, "availableAmount", 57_000);
        amount(detail, "shortfallAmount", 102_000);
        amount(detail, "achievementRate", 46);
        amount(detail, "participantCount", 3);
        List<String> names = new ArrayList<>();
        detail.path("participantNames").forEach(name -> names.add(name.stringValue()));
        assertThat(names).hasSize(2).doesNotHaveDuplicates()
                .isSubsetOf(List.of("한소연", "박다온", "최다인"));
        assertThat(detail.path("myParticipation").isNull()).isTrue();
        assertThat(detail.toString()).doesNotContain("비공개 메시지", "UNPAID", "MESSAGE_ONLY",
                "notifiedAmount", "notifiedAt", "email", "participationCode", "giftToken", "memberId");
    }

    @Test
    void 목표를_확인_완료로_채우면_달성이고_쓰기_동작은_허용하지_않는다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        row(opened, guest, GOAL, "CONFIRMED", "축하해요");
        JsonNode detail = detail(guest, opened);
        assertThat(detail.path("status").stringValue()).isEqualTo("ACHIEVED");
        assertThat(detail.path("myParticipation").path("depositStatus").stringValue()).isEqualTo("CONFIRMED");
        amount(detail, "confirmedAmount", GOAL);
        amount(detail, "availableAmount", 0);
        amount(detail, "shortfallAmount", 0);
        assertNoActions(detail);
    }

    @Test
    void 실제_송금_알림으로_참여_마감되고_마감_시각에는_메시지_동작도_막는다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        notify(guest, opened, GOAL, "축하해요");
        CLOCK.set(FundingProgressCalculator.deadlineAt(END_DATE).minusSeconds(1));
        JsonNode before = detail(guest, opened);
        assertThat(before.path("status").stringValue()).isEqualTo("PARTICIPATION_CLOSED");
        assertThat(before.path("canParticipate").asBoolean()).isFalse();
        assertThat(before.path("canDeleteMessage").asBoolean()).isTrue();
        CLOCK.set(FundingProgressCalculator.deadlineAt(END_DATE));
        JsonNode after = detail(guest, opened);
        assertThat(after.path("status").stringValue()).isEqualTo("PARTICIPATION_CLOSED");
        amount(after, "pendingAmount", GOAL);
        amount(after, "confirmedAmount", 0);
        amount(after, "availableAmount", 0);
        assertNoActions(after);
        String anotherGuest = member("하람");
        grant(anotherGuest, opened);
        assertNoActions(detail(anotherGuest, opened));
    }

    @Test
    void 실패한_펀딩의_본인_확인_대기는_유지된다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        row(opened, member("현수"), 87_000, "CONFIRMED", null);
        notify(guest, opened, 20_000, null);
        CLOCK.set(FundingProgressCalculator.deadlineAt(END_DATE));
        JsonNode detail = detail(guest, opened);
        assertThat(detail.path("status").stringValue()).isEqualTo("FAILED");
        assertThat(detail.path("myParticipation").path("depositStatus").stringValue()).isEqualTo("PENDING");
        amount(detail, "confirmedAmount", 87_000);
        amount(detail, "shortfallAmount", 102_000);
        assertNoActions(detail);
        assertThat(jdbc.sql("SELECT deposit_status FROM funding_participations WHERE funding_id = ? AND member_id = ?")
                .params(opened.fundingId(), guest).query(String.class).single()).isEqualTo("PENDING");
    }

    @Test
    void 실제_취소한_펀딩은_취소_시각과_기존_집계를_반환한다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        row(opened, guest, 87_000, "CONFIRMED", "축하해요");
        JsonNode canceled = ok(request(owner, "POST", detailPath(opened) + "/cancel", null));
        JsonNode detail = detail(guest, opened);
        assertThat(detail.path("status").stringValue()).isEqualTo("CANCELED");
        assertThat(detail.path("canceledAt")).isEqualTo(canceled.path("canceledAt"));
        assertThat(detail.path("myParticipation").path("depositStatus").stringValue()).isEqualTo("CONFIRMED");
        amount(detail, "confirmedAmount", 87_000);
        assertNoActions(detail);
    }

    @Test
    void 메시지만_남긴_회원은_참여_시각을_보고_금액_참여가_가능하다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        row(opened, guest, 0, "MESSAGE_ONLY", "메시지만 남겼어요");

        JsonNode detail = detail(guest, opened);
        JsonNode mine = detail.path("myParticipation");
        assertThat(mine.path("depositStatus").stringValue()).isEqualTo("MESSAGE_ONLY");
        assertThat(mine.path("message").stringValue()).isEqualTo("메시지만 남겼어요");
        assertThat(mine.path("notifiedAt").isNull()).isTrue();
        assertThat(mine.path("participatedAt").stringValue()).isEqualTo("2026-12-10T03:00:00.000000Z");
        amount(mine, "notifiedAmount", 0);
        amount(detail, "participantCount", 0);
        assertThat(detail.path("canParticipate").asBoolean()).isTrue();
        assertThat(detail.path("canDeleteMessage").asBoolean()).isTrue();
        assertThat(detail.path("canWriteMessage").asBoolean()).isFalse();
    }

    @Test
    void 금액만_참여한_회원은_마감_전_메시지만_작성할_수_있다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        notify(guest, opened, 20_000, null);
        JsonNode detail = detail(guest, opened);
        assertThat(detail.path("myParticipation").path("message").isNull()).isTrue();
        assertThat(detail.path("myParticipation").path("depositStatus").stringValue()).isEqualTo("PENDING");
        assertThat(detail.path("canParticipate").asBoolean()).isFalse();
        assertThat(detail.path("canWriteMessage").asBoolean()).isTrue();
        assertThat(detail.path("canDeleteMessage").asBoolean()).isFalse();
    }

    @Test
    void 미입금은_본인_기존_금액을_표시하되_신규_참여를_막는다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        row(opened, guest, 20_000, "UNPAID", null);
        JsonNode detail = detail(guest, opened);
        assertThat(detail.path("canParticipate").asBoolean()).isFalse();
        JsonNode mine = detail.path("myParticipation");
        assertThat(mine.path("depositStatus").stringValue()).isEqualTo("UNPAID");
        amount(mine, "notifiedAmount", 20_000);
        amount(detail, "availableAmount", GOAL);
        amount(detail, "participantCount", 0);
    }

    @Test
    void 집계_조회_직후_참여가_커밋되어도_상세_한_건은_같은_스냅샷을_본다() throws Exception {
        OpenFundingResponse opened = openSurprise();
        grant(guest, opened);
        CountDownLatch aggregateRead = new CountDownLatch(1);
        CountDownLatch writerDone = new CountDownLatch(1);
        AtomicBoolean first = new AtomicBoolean(true);
        doAnswer(invocation -> {
            Object rows = invocation.callRealMethod();
            if (first.compareAndSet(true, false)) {
                aggregateRead.countDown();
                assertThat(writerDone.await(15, TimeUnit.SECONDS)).isTrue();
            }
            return rows;
        }).when(participations).findAll(opened.fundingId());

        var reading = HTTP.sendAsync(httpRequest(guest, "GET", detailPath(opened), null),
                HttpResponse.BodyHandlers.ofString());
        try {
            assertThat(aggregateRead.await(15, TimeUnit.SECONDS)).isTrue();
            notify(guest, opened, 20_000, null);
        } finally {
            writerDone.countDown();
        }
        JsonNode snapshot = ok(reading.get(20, TimeUnit.SECONDS));
        assertThat(snapshot.path("myParticipation").isNull()).isTrue();
        amount(snapshot, "pendingAmount", 0);
        amount(snapshot, "participantCount", 0);
        JsonNode latest = detail(guest, opened);
        assertThat(latest.path("myParticipation").path("depositStatus").stringValue()).isEqualTo("PENDING");
        amount(latest, "pendingAmount", 20_000);
        amount(latest, "participantCount", 1);
    }

    private String member(String name) {
        return members.join("KAKAO", UUID.randomUUID().toString(), null, name, Instant.now(clock));
    }

    private String lookup() {
        return lookups.saveVerified(new AccountHolderLookup(owner, "004", "1234567890", "유나"));
    }

    private OpenFundingResponse openSurprise() throws Exception {
        return open("""
                {"lookupId":"%s","type":"SURPRISE","recipientName":"지윤","endDate":"%s","goalConfirmed":true,
                 "items":[{"name":"카메라","price":149000},{"name":"필름","price":40000}]}
                """.formatted(lookup(), END_DATE));
    }

    private OpenFundingResponse open(String body) throws Exception {
        HttpResponse<String> response = request(owner, "POST", "/v1/fundings", body);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return json.readValue(response.body(), OpenFundingResponse.class);
    }

    private String wish(String body) throws Exception {
        HttpResponse<String> response = request(owner, "POST", "/v1/wish/items", body);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return json.readTree(response.body()).path("id").stringValue();
    }

    private void grant(String member, OpenFundingResponse opened) throws Exception {
        ok(request(member, "POST", "/v1/fundings/participation-code",
                """
                {"code":"%s","fundingId":"%s"}
                """.formatted(opened.participationCode(), opened.fundingId())));
    }

    private JsonNode notify(String member, OpenFundingResponse opened, long value, String message) throws Exception {
        String body = json.createObjectNode().put("amount", value).put("message", message).toString();
        HttpResponse<String> response = request(member, "POST", detailPath(opened) + "/participations", body);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return json.readTree(response.body());
    }

    /** 아직 구현되지 않은 14-61 상태 전이 및 메시지만 참여를 대신하는 읽기 테스트 fixture. */
    private void row(OpenFundingResponse opened, String member, long amount, String status, String message) {
        var time = NOW.atOffset(ZoneOffset.UTC);
        var notified = amount > 0 ? time : null;
        jdbc.sql("""
                INSERT INTO funding_participations
                    (id, funding_id, member_id, notified_amount, notified_at, deposit_status, message, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """).params(NanoId.generate(), opened.fundingId(), member, amount, notified, status, message, time, time)
                .update();
    }

    private JsonNode detail(String member, OpenFundingResponse opened) throws Exception {
        JsonNode body = ok(request(member, "GET", detailPath(opened), null));
        assertThat(body.toString()).doesNotContain("accountNumber", "holderName", "bankCode", "1234567890");
        return body;
    }

    private static void amount(JsonNode body, String key, long value) {
        assertThat(body.path(key).isIntegralNumber()).as(key).isTrue();
        assertThat(body.path(key).asLong()).as(key).isEqualTo(value);
    }

    private static void assertNoActions(JsonNode body) {
        assertThat(body.path("canParticipate").asBoolean()).isFalse();
        assertThat(body.path("canWriteMessage").asBoolean()).isFalse();
        assertThat(body.path("canDeleteMessage").asBoolean()).isFalse();
    }

    private JsonNode ok(HttpResponse<String> response) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json.readTree(response.body());
    }

    private static String detailPath(OpenFundingResponse opened) {
        return "/v1/fundings/" + opened.fundingId();
    }

    private HttpResponse<String> request(String member, String method, String path, String body) throws Exception {
        return HTTP.send(httpRequest(member, method, path, body), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest httpRequest(String member, String method, String path, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(30));
        if (member != null) {
            Instant now = Instant.now(clock);
            builder.header("Cookie", "AT=" + tokens.issue(member, now, now.plusSeconds(60)));
        }
        if (body == null) {
            return builder.method(method, HttpRequest.BodyPublishers.noBody()).build();
        }
        return builder.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body)).build();
    }
}
