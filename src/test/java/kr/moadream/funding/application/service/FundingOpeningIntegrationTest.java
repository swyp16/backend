package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;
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
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Command;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Item;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Result;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.funding.domain.ParticipationCode;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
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
class FundingOpeningIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-12T16:00:00Z");
    private static final LocalDate END_DATE = LocalDate.parse("2026-12-20");

    @TestBean
    Clock clock;

    static Clock clock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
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
    WishlistUseCase wishlist;

    @Autowired
    OpenFundingUseCase opening;

    private String owner;
    private String lookupId;

    @BeforeEach
    void setUp() {
        owner = member("개설자");
        lookupId = lookups.saveVerified(new AccountHolderLookup(owner, "004", "1234567890", "다른 예금주"));
    }

    @Test
    void 친구_몰래_펀딩을_열고_수정한_목표_금액과_다음_날_자정_마감을_저장한다() throws Exception {
        MvcTestResult response = post(owner, surprise(lookupId));
        assertThat(response).hasStatus(201).bodyJson().extractingPath("$.fundingId").asString()
                .matches("[A-Za-z0-9]{12}");
        assertThat(response).bodyJson().extractingPath("$.participationCode").asString()
                .matches(Policy.PARTICIPATION_CODE_PATTERN);
        assertThat(response).bodyJson().extractingPath("$.recipientName").isEqualTo("친구");

        Map<String, Object> funding = funding();
        assertThat(funding).containsEntry("type", "SURPRISE").containsEntry("goal_amount", 2500L)
                .containsEntry("recipient_name", "친구").containsEntry("bank_code", "004");
        assertThat(jdbc.sql("SELECT deadline_at FROM fundings WHERE lookup_id = ?")
                .param(lookupId).query(OffsetDateTime.class).single())
                .isEqualTo(OffsetDateTime.parse("2026-12-20T15:00:00Z"));
        assertThat(funding.get("account_number")).isNotNull().isNotEqualTo("1234567890");
        assertThat(funding.get("holder_name")).isNotNull().isNotEqualTo("다른 예금주");
        assertThat(funding.get("gift_token")).isNotNull().isNotEqualTo(funding.get("participation_code"));
        assertThat(itemNames()).containsExactly("첫 상품", "둘째 상품");
        assertThat(used()).isTrue();
        assertThat(response).bodyJson().extractingPath("$.shareLink").isEqualTo("/f/" + funding.get("id"));

        // 응답을 잃고 같은 요청을 다시 보내면 같은 본문을 돌려주고 펀딩은 한 건이다.
        MvcTestResult retried = post(owner, surprise(lookupId));
        assertThat(retried).hasStatus(201);
        assertThat(retried.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo(response.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(fundingCount()).isEqualTo(1L);
    }

    @Test
    void 내_위시_펀딩은_선택_순으로_복사하고_선택한_상품만_제거한다() {
        String first = wish(owner, "먼저 담은 상품");
        String second = wish(owner, "나중에 담은 상품");
        String unselected = wish(owner, "남길 상품");
        String request = myWish(lookupId, second, first);

        assertThat(post(owner, request)).hasStatus(201).bodyJson().extractingPath("$.recipientName").isEqualTo("개설자");
        assertThat(funding()).containsEntry("type", "MY_WISH").containsEntry("goal_amount", 4000L)
                .containsEntry("recipient_name", "개설자").containsKey("gift_token");
        assertThat(itemNames()).containsExactly("나중에 담은 상품", "먼저 담은 상품");
        assertThat(wishIds()).containsExactly(unselected);
        assertThat(post(owner, request)).hasStatus(201);
        assertThat(post(owner, myWish(lookupId, first, second))).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_LOOKUP_UNAVAILABLE");
        assertThat(fundingCount()).isEqualTo(1L);
    }

    @Test
    void 다른_회원의_조회_기록과_위시_상품은_404다() {
        String another = member("다른 회원");
        assertThat(post(another, surprise(lookupId))).hasStatus(404).bodyJson()
                .extractingPath("$.code").isEqualTo("NOT_FOUND");
        String othersWish = wish(another, "다른 상품");
        assertThat(post(owner, myWish(lookupId, wish(owner, "내 상품"), othersWish))).hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
        // 소유 확인이 마감일 오류(400)보다 먼저다.
        assertThat(post(owner, myWish(lookupId, othersWish, wish(owner, "또 다른 내 상품"))
                .replace(END_DATE.toString(), "2026-12-01"))).hasStatus(404)
                .bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
        assertThat(fundingCount()).isZero();
        assertThat(used()).isFalse();
        assertThat(wishIds()).hasSize(2);
    }

    @Test
    void 다른_회원의_조회_기록과_없는_조회_기록의_응답은_상태_Content_Type_본문_전체가_같다() throws Exception {
        String another = member("다른 회원");
        MvcTestResult missing = post(another, surprise("NoSuchLookup"));
        assertSameNotFound(post(another, surprise(lookupId)), missing);

        // 개설에 쓴 뒤에도 다른 회원에게는 없는 기록과 같다(이미 열린 펀딩의 결과를 내주지 않는다).
        assertThat(post(owner, surprise(lookupId))).hasStatus(201);
        assertSameNotFound(post(another, surprise(lookupId)), missing);
    }

    @Test
    void 다른_회원의_위시_상품과_없는_위시_상품의_응답은_상태_Content_Type_본문_전체가_같다() throws Exception {
        String mine = wish(owner, "내 상품");
        String othersWish = wish(member("다른 회원"), "다른 상품");

        MvcTestResult missing = post(owner, myWish(lookupId, mine, "NoSuchWish01"));
        assertSameNotFound(post(owner, myWish(lookupId, mine, othersWish)), missing);
        assertThat(fundingCount()).isZero();
        assertThat(used()).isFalse();
        assertThat(wishIds()).containsExactly(mine);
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

    @Test
    void 상품_저장_실패로_모든_변경을_롤백하고_같은_요청을_다시_처리한다() {
        String first = wish(owner, "첫 상품");
        String second = wish(owner, "실패를 유도할 상품");
        String request = myWish(lookupId, first, second);
        jdbc.sql("""
                ALTER TABLE funding_items ADD CONSTRAINT test_fail_funding_item
                CHECK (name <> '실패를 유도할 상품') NOT VALID
                """).update();
        try {
            assertThat(post(owner, request)).hasStatus(500).bodyJson()
                    .extractingPath("$.code").isEqualTo("FUNDING_OPEN_FAILED");
            assertThat(fundingCount()).isZero();
            assertThat(wishIds()).containsExactlyInAnyOrder(first, second);
            assertThat(used()).isFalse();
        } finally {
            jdbc.sql("ALTER TABLE funding_items DROP CONSTRAINT test_fail_funding_item").update();
        }

        assertThat(post(owner, request)).hasStatus(201);
        assertThat(fundingCount()).isEqualTo(1L);
        assertThat(itemNames()).containsExactly("첫 상품", "실패를 유도할 상품");
        assertThat(wishIds()).isEmpty();
        assertThat(used()).isTrue();
    }

    @Test
    void 동시_제출과_응답을_잃은_뒤_재제출에도_같은_개설_결과를_돌려준다() throws Exception {
        Command command = new Command(lookupId, FundingType.SURPRISE, "친구", null,
                List.of(new Item("상품", 2000L, null, null, null)), null, true, END_DATE);
        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                start.await();
                return opening.open(owner, command);
            });
            var second = executor.submit(() -> {
                start.await();
                return opening.open(owner, command);
            });
            start.countDown();
            Result opened = first.get(10, TimeUnit.SECONDS);
            assertThat(second.get(10, TimeUnit.SECONDS)).isEqualTo(opened);
            assertThat(opening.open(owner, command)).isEqualTo(opened);
        }

        assertThat(fundingCount()).isEqualTo(1L);
        assertThat(itemNames()).containsExactly("상품");
    }

    @Test
    void 다른_펀딩과_참여코드가_충돌하면_다른_코드로_개설한다() {
        String nextLookupId = lookups.saveVerified(new AccountHolderLookup(owner, "004", "1234567890", "예금주"));
        try (var codes = mockStatic(ParticipationCode.class)) {
            codes.when(ParticipationCode::generate).thenReturn("DUP001", "DUP001", "NEW001");
            assertThat(post(owner, surprise(lookupId))).hasStatus(201).bodyJson()
                    .extractingPath("$.participationCode").isEqualTo("DUP001");
            assertThat(post(owner, surprise(nextLookupId))).hasStatus(201).bodyJson()
                    .extractingPath("$.participationCode").isEqualTo("NEW001");
        }
        assertThat(jdbc.sql("SELECT count(DISTINCT gift_token) FROM fundings WHERE owner_id = ?")
                .param(owner).query(Long.class).single()).isEqualTo(2L);
    }

    @Test
    void 로그인과_목표_금액_확인과_KST_마감일_범위를_검증한다() {
        String request = surprise(lookupId);
        assertThat(mvc.post().uri("/v1/fundings").contentType(MediaType.APPLICATION_JSON).content(request))
                .hasStatus(401);
        assertThat(post(owner, request.replace("true", "false"))).hasStatus(400).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_OPEN_INVALID");
        assertThat(post(owner, request.replace("2500", "999"))).hasStatus(400);
        assertThat(post(owner, request.replace(END_DATE.toString(), "2026-12-12"))).hasStatus(400);
        assertThat(post(owner, request.replace(END_DATE.toString(), "2027-06-14"))).hasStatus(400);
        assertThat(used()).isFalse();
        assertThat(post(owner, request.replace(END_DATE.toString(), "2027-06-13"))).hasStatus(201);
    }

    @Test
    void 같은_조회_기록으로_내용이_다른_친구_몰래_펀딩을_보내면_409이고_기존_펀딩은_그대로다() {
        assertThat(post(owner, surprise(lookupId))).hasStatus(201);
        assertThat(post(owner, surprise(lookupId).replace("2500", "3000"))).hasStatus(409).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_LOOKUP_UNAVAILABLE");
        assertThat(fundingCount()).isEqualTo(1L);
        assertThat(funding()).containsEntry("goal_amount", 2500L);
    }

    @Test
    void 받는_사람_이름은_비었거나_제어_문자가_있으면_400이고_앞뒤_공백을_뺀다() {
        String request = surprise(lookupId);
        assertThat(post(owner, request.replace("\"친구\"", "\"   \""))).hasStatus(400).bodyJson()
                .extractingPath("$.code").isEqualTo("FUNDING_OPEN_INVALID");
        assertThat(post(owner, request.replace("\"recipientName\":\"친구\",", ""))).hasStatus(400);
        assertThat(post(owner, request.replace("\"친구\"", "\"친\\u0007구\""))).hasStatus(400).bodyJson()
                .extractingPath("$.code").isEqualTo("BAD_REQUEST");
        assertThat(used()).isFalse();

        assertThat(post(owner, request.replace("\"친구\"", "\"  친구  \""))).hasStatus(201).bodyJson()
                .extractingPath("$.recipientName").isEqualTo("친구");
        assertThat(funding()).containsEntry("recipient_name", "친구");
    }

    private String member(String name) {
        return members.join("KAKAO", UUID.randomUUID().toString(), null, name, NOW);
    }

    private String wish(String memberId, String name) {
        return wishlist.add(memberId, new WishItemCommand(name, 2000L, "상점", "https://store.test/p", null)).id();
    }

    private MvcTestResult post(String memberId, String body) {
        return mvc.post().uri("/v1/fundings").contentType(MediaType.APPLICATION_JSON).content(body)
                .with(authentication(UsernamePasswordAuthenticationToken.authenticated(memberId, null, List.of())))
                .exchange();
    }

    private static String surprise(String id) {
        return """
                {"lookupId":"%s","type":"SURPRISE","recipientName":"친구","endDate":"%s",
                 "goalConfirmed":true,"goalAmount":2500,
                 "items":[{"name":"첫 상품","price":2000},{"name":"둘째 상품","price":3000}]}
                """.formatted(id, END_DATE);
    }

    private static String myWish(String id, String first, String second) {
        return """
                {"lookupId":"%s","type":"MY_WISH","endDate":"%s","goalConfirmed":true,"wishItemIds":["%s","%s"]}
                """.formatted(id, END_DATE, first, second);
    }

    private Map<String, Object> funding() {
        return jdbc.sql("SELECT * FROM fundings WHERE lookup_id = ?").param(lookupId).query().singleRow();
    }

    private List<String> itemNames() {
        return jdbc.sql("""
                SELECT i.name FROM funding_items i JOIN fundings f ON f.id = i.funding_id
                WHERE f.lookup_id = ? ORDER BY i.position
                """).param(lookupId).query(String.class).list();
    }

    private List<String> wishIds() {
        return jdbc.sql("SELECT id FROM wish_items WHERE member_id = ?").param(owner).query(String.class).list();
    }

    private long fundingCount() {
        return jdbc.sql("SELECT count(*) FROM fundings WHERE lookup_id = ?").param(lookupId).query(Long.class).single();
    }

    private boolean used() {
        return jdbc.sql("SELECT used_at IS NOT NULL FROM account_holder_lookups WHERE id = ?")
                .param(lookupId).query(Boolean.class).single();
    }
}
