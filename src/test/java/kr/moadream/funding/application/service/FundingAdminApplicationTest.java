package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.funding.application.port.inbound.CancelFundingUseCase;
import kr.moadream.funding.application.port.inbound.ExtendFundingUseCase;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Command;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Item;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;

@SpringBootTest(properties = "app.admin.secret-key=funding-admin-test-key")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FundingAdminApplicationTest {

    private static final String HEADER = "X-Backoffice-Secret-Key";
    private static final String KEY = "funding-admin-test-key";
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
    MockMvcTester mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JoinMemberUseCase members;

    @Autowired
    AccountHolderLookupRecordPort lookups;

    @Autowired
    OpenFundingUseCase opening;

    @Autowired
    CancelFundingUseCase cancellation;

    @Autowired
    ExtendFundingUseCase extension;

    private String yuna;
    private String minho;
    private String first;
    private String second;
    private String third;

    @BeforeEach
    void setUp() {
        jdbc.sql("TRUNCATE TABLE fundings CASCADE").update();
        CLOCK.set(NOW);
        yuna = member("김유나");
        minho = member("이민호");
        first = open(yuna, "지윤", END_DATE);
        CLOCK.set(NOW.plusSeconds(60));
        second = open(yuna, "수아", END_DATE.plusDays(30));
        CLOCK.set(NOW.plusSeconds(120));
        third = open(minho, "현우", END_DATE.plusDays(30));
    }

    @Test
    void 키가_없거나_틀리면_401이다() {
        for (String key : new String[] {null, "wrong-test-key"}) {
            for (String path : new String[] {"/v1/admin/fundings", "/v1/admin/fundings/" + first}) {
                MockMvcRequestBuilder request = mvc.get().uri(path);
                assertThat(key == null ? request : request.header(HEADER, key))
                        .hasStatus(HttpStatus.UNAUTHORIZED)
                        .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
            }
        }
    }

    @Test
    void 목록은_개설_최신순이고_한_줄의_모양이_정해져_있다() throws Exception {
        assertThat(admin("/v1/admin/fundings?size=2")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"items":[
                  {"id":"%s","type":"SURPRISE","status":"IN_PROGRESS","recipientName":"현우","ownerId":"%s",
                   "goalAmount":5000,"endDate":"2027-01-19","openedAt":"2026-12-12T16:02:00.000000Z"},
                  {"id":"%s","type":"SURPRISE","status":"IN_PROGRESS","recipientName":"수아","ownerId":"%s",
                   "goalAmount":5000,"endDate":"2027-01-19","openedAt":"2026-12-12T16:01:00.000000Z"}],
                 "page":0,"size":2,"totalCount":3,"hasNext":true}""".formatted(third, minho, second, yuna));
        assertThat(ids("/v1/admin/fundings?size=2&page=1")).containsExactly(first);
    }

    @Test
    void 개설자와_검색어로_거른다() throws Exception {
        assertThat(ids("/v1/admin/fundings?ownerId=" + yuna)).containsExactly(second, first);
        assertThat(ids("/v1/admin/fundings?q=" + first)).containsExactly(first);
        assertThat(ids("/v1/admin/fundings?q= 수 ")).containsExactly(second);
        assertThat(ids("/v1/admin/fundings?q=" + code(third))).containsExactly(third);
        assertThat(ids("/v1/admin/fundings?q=%25")).isEmpty();
        assertThat(ids("/v1/admin/fundings?type=MY_WISH")).isEmpty();
        assertThat(ids("/v1/admin/fundings?type=SURPRISE&ownerId=" + minho)).containsExactly(third);
    }

    @Test
    void 상태는_마감_시각과_취소를_반영한_지금_상태로_거른다() throws Exception {
        cancellation.cancel(minho, third);
        CLOCK.set(DEADLINE);

        assertThat(ids("/v1/admin/fundings?status=IN_PROGRESS")).containsExactly(second);
        assertThat(ids("/v1/admin/fundings?status=FAILED")).containsExactly(first);
        assertThat(ids("/v1/admin/fundings?status=CANCELED")).containsExactly(third);
        assertThat(ids("/v1/admin/fundings?status=ACHIEVED")).isEmpty();
        assertThat(ids("/v1/admin/fundings?status=PARTICIPATION_CLOSED")).isEmpty();
        assertThat(admin("/v1/admin/fundings")).bodyJson()
                .extractingPath("$.items[*].status").asArray().containsExactly("CANCELED", "IN_PROGRESS", "FAILED");
    }

    @Test
    void 상세는_상품과_연장_횟수를_주고_계좌번호와_예금주를_가린다() {
        extension.extend(yuna, first, END_DATE);

        assertThat(admin("/v1/admin/fundings/" + first)).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"id":"%s","type":"SURPRISE","status":"IN_PROGRESS","recipientName":"지윤","ownerId":"%s",
                 "goalAmount":5000,"endDate":"2026-12-27","openedAt":"2026-12-12T16:00:00.000000Z",
                 "extensionCount":1,"canceledAt":null,"participationCode":"%s","bankCode":"004",
                 "maskedAccountNumber":"******7890","maskedHolderName":"홍**",
                 "items":[{"name":"첫 상품","price":2000,"storeName":"상점","url":"https://store.test/p"},
                          {"name":"둘째 상품","price":3000,"storeName":null,"url":null}]}"""
                .formatted(first, yuna, code(first)));
    }

    @Test
    void 취소한_펀딩의_상세는_취소_시각을_준다() {
        CLOCK.set(NOW.plusSeconds(300));
        cancellation.cancel(yuna, first);

        assertThat(admin("/v1/admin/fundings/" + first)).hasStatusOk().bodyJson()
                .extractingPath("$.canceledAt").isEqualTo("2026-12-12T16:05:00.000000Z");
        assertThat(admin("/v1/admin/fundings/" + first)).bodyJson()
                .extractingPath("$.status").isEqualTo("CANCELED");
    }

    @Test
    void 없는_펀딩은_404이고_잘못된_파라미터는_400이다() {
        assertThat(admin("/v1/admin/fundings/NoSuchFund01")).hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("FUNDING_NOT_FOUND");
        for (String query : new String[] {"status=DONE", "type=surprise", "size=0", "q=" + "가".repeat(101),
            "ownerId=" + "a".repeat(13)}) {
            assertThat(admin("/v1/admin/fundings?" + query)).hasStatus(HttpStatus.BAD_REQUEST)
                    .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        }
    }

    @Test
    void 가리는_규칙() {
        assertThat(AdminFundingService.maskAccountNumber("1234567890")).isEqualTo("******7890");
        assertThat(AdminFundingService.maskAccountNumber("12345")).isEqualTo("*2345");
        assertThat(AdminFundingService.maskAccountNumber("1234")).isEqualTo("****");
        assertThat(AdminFundingService.maskHolderName("홍길동")).isEqualTo("홍**");
        assertThat(AdminFundingService.maskHolderName("홍")).isEqualTo("*");
        assertThat(AdminFundingService.maskHolderName("😀가")).isEqualTo("😀*");
    }

    private MockMvcRequestBuilder admin(String uri) {
        return mvc.get().uri(uri).header(HEADER, KEY);
    }

    private List<String> ids(String uri) throws Exception {
        var result = admin(uri).exchange();
        assertThat(result).hasStatusOk();
        return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.items[*].id");
    }

    private String code(String fundingId) {
        return jdbc.sql("SELECT participation_code FROM fundings WHERE id = ?").param(fundingId)
                .query(String.class).single();
    }

    private String member(String name) {
        return members.join("KAKAO", UUID.randomUUID().toString(), null, name, NOW);
    }

    private String open(String memberId, String recipientName, LocalDate endDate) {
        String lookupId = lookups.saveVerified(new AccountHolderLookup(memberId, "004", "1234567890", "홍길동"));
        return opening.open(memberId, new Command(lookupId, FundingType.SURPRISE, recipientName, null,
                List.of(new Item("첫 상품", 2000L, "상점", "https://store.test/p", null),
                        new Item("둘째 상품", 3000L, null, null, null)), null, true, endDate)).fundingId();
    }
}
