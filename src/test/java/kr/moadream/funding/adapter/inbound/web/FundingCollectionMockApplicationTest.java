package kr.moadream.funding.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.CommonConfig;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

/** 설명에 적은 mock 입력값대로 화면 분기가 나오는지 고정한다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class FundingCollectionMockApplicationTest {

    @Autowired
    MockMvc mvc;

    /** 요청과 기대값이 같은 날짜를 보게 시계를 고정한다. UTC 로는 12/10 이지만 KST 로는 12/11 00:30 이다. */
    @TestBean
    Clock clock;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-10T15:30:00Z"), ZoneOffset.UTC);
    }

    @Test
    void 진행_중인_펀딩의_요약은_내_활동_mock과_같은_금액이고_확인_대기를_센다() throws Exception {
        mvc.perform(get("/v1/fundings/{fundingId}/collection", "Mock0Fund001"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"fundingId":"Mock0Fund001","title":"지윤 생일 선물","status":"IN_PROGRESS",
                         "endDate":"%s","remainingDays":4,"goalAmount":189000,"confirmedAmount":87000,
                         "achievementRate":46,"shortfallAmount":102000,"pendingCount":2,"pendingAmount":50000,"confirmedCount":2,
                         "totalCount":6,"remainingExtensionCount":3,"extendable":true,"deadlineBannerVisible":false,
                         "shareLink":"/f/Mock0Fund001","participationCode":"MOA006"}
                        """.formatted(today().plusDays(4)), JsonCompareMode.STRICT));
    }

    @Test
    void 확인_대기_탭이_기본이고_전체_탭은_확인_대기_나머지_메시지만_순서다() throws Exception {
        mvc.perform(get("/v1/fundings/{fundingId}/collection/participations", "Mock0Fund001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.items[*].participationId")
                        .value(Matchers.contains("Mock0Part001", "Mock0Part002")))
                .andExpect(jsonPath("$.items[0].participantName").value("박서준"))
                .andExpect(jsonPath("$.items[0].notifiedAt").value("2026-12-10T09:20:00.000000Z"))
                .andExpect(jsonPath("$.items[0].notifiedAmount").value(30000))
                .andExpect(jsonPath("$.items[0].depositStatus").value("PENDING"))
                .andExpect(jsonPath("$.items[0].message").doesNotExist());

        mvc.perform(get("/v1/fundings/{fundingId}/collection/participations", "Mock0Fund001").param("tab", "ALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(6))
                .andExpect(jsonPath("$.items[*].depositStatus").value(Matchers.contains(
                        "PENDING", "PENDING", "CONFIRMED", "UNPAID", "CONFIRMED", "MESSAGE_ONLY")));

        mvc.perform(get("/v1/fundings/{fundingId}/collection/participations", "Mock0Fund001")
                        .param("tab", "ALL").param("page", "1").param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void 확인_완료_탭은_확인_완료_건만_주고_건수는_요약의_confirmedCount와_같다() throws Exception {
        mvc.perform(get("/v1/fundings/{fundingId}/collection/participations", "Mock0Fund001")
                        .param("tab", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.items[*].depositStatus").value(Matchers.contains("CONFIRMED", "CONFIRMED")));
        // 실패한 펀딩의 돌려줄 사람 목록이다.
        mvc.perform(get("/v1/fundings/{fundingId}/collection/participations", "Mock0Fund004")
                        .param("tab", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.items[0].notifiedAmount").value(120000));
        mvc.perform(get("/v1/fundings/{fundingId}/collection", "Mock0Fund004"))
                .andExpect(jsonPath("$.confirmedCount").value(1))
                .andExpect(jsonPath("$.confirmedAmount").value(120000));
    }

    @Test
    void 마감_임박_배너는_남은_기간과_연장_횟수로_정해진다() throws Exception {
        mvc.perform(get("/v1/fundings/{fundingId}/collection", "Mock0Fund013"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingDays").value(2))
                .andExpect(jsonPath("$.remainingExtensionCount").value(1))
                .andExpect(jsonPath("$.extendable").value(true))
                .andExpect(jsonPath("$.deadlineBannerVisible").value(true))
                .andExpect(jsonPath("$.totalCount").value(0))
                .andExpect(jsonPath("$.participationCode").value("MOA004"));
        mvc.perform(get("/v1/fundings/{fundingId}/collection", "Mock0Fund014"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingExtensionCount").value(0))
                .andExpect(jsonPath("$.extendable").value(false))
                .andExpect(jsonPath("$.deadlineBannerVisible").value(false));
        mvc.perform(get("/v1/fundings/{fundingId}/collection/participations", "Mock0Fund013"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void 끝난_펀딩도_조회되고_남은_날_수는_null이다() throws Exception {
        mvc.perform(get("/v1/fundings/{fundingId}/collection", "Mock0Fund003"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACHIEVED"))
                .andExpect(jsonPath("$.endDate").value("2026-12-05"))
                .andExpect(jsonPath("$.remainingDays").value(Matchers.nullValue()))
                .andExpect(jsonPath("$.confirmedAmount").value(389000))
                .andExpect(jsonPath("$.achievementRate").value(100))
                // 끝난 펀딩은 횟수가 남아 있어도 연장할 수 없다.
                .andExpect(jsonPath("$.remainingExtensionCount").value(3))
                .andExpect(jsonPath("$.extendable").value(false))
                .andExpect(jsonPath("$.shortfallAmount").value(0));
        mvc.perform(get("/v1/fundings/{fundingId}/collection", "Mock0Fund004"))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.confirmedAmount").value(120000))
                .andExpect(jsonPath("$.pendingCount").value(1));
        mvc.perform(get("/v1/fundings/{fundingId}/collection", "Mock0Fund005"))
                .andExpect(jsonPath("$.status").value("CANCELED"))
                .andExpect(jsonPath("$.confirmedAmount").value(50000));
    }

    @Test
    void 모르는_펀딩과_다른_사람의_펀딩은_404다() throws Exception {
        // Mock0Fund002 는 mock 회원이 참여한 다른 사람의 펀딩이다.
        for (String fundingId : new String[] {"Mock0Fund002", "NoSuchFund01"}) {
            mvc.perform(get("/v1/fundings/{fundingId}/collection", fundingId))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
            mvc.perform(get("/v1/fundings/{fundingId}/collection/participations", fundingId))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @Test
    void 요약이_준_참여코드로_입장_mock을_부르면_개설자_상세가_열린다() throws Exception {
        mvc.perform(post("/v1/fundings/participation-code").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"MOA006\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundingId").value("Mock0Fund001"))
                .andExpect(jsonPath("$.role").value("OWNER"));
    }

    @Test
    void 끝난_펀딩의_요약이_준_공유_링크와_참여코드도_입장_mock이_안다() throws Exception {
        String[][] ended = {{"Mock0Fund003", "ACHIEVED"}, {"Mock0Fund004", "FAILED"}, {"Mock0Fund005", "CANCELED"}};
        for (String[] funding : ended) {
            String summary = mvc.perform(get("/v1/fundings/{fundingId}/collection", funding[0]))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.shareLink").value("/f/" + funding[0]))
                    .andReturn().getResponse().getContentAsString();
            String code = JsonPath.read(summary, "$.participationCode");

            mvc.perform(get("/v1/fundings/{fundingId}/entry", funding[0]))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.result").value("ENDED_DETAIL"))
                    .andExpect(jsonPath("$.role").value("OWNER"))
                    .andExpect(jsonPath("$.status").value(funding[1]));
            mvc.perform(post("/v1/fundings/participation-code").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"code\":\"" + code + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.fundingId").value(funding[0]))
                    .andExpect(jsonPath("$.result").value("CLOSED"))
                    .andExpect(jsonPath("$.role").value("OWNER"));
        }
    }

    @Test
    void Swagger에_응답_코드와_필드_설명이_노출된다() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/v1/fundings/{fundingId}/collection'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/v1/fundings/{fundingId}/collection/participations'].get"
                        + ".responses['400']").exists())
                .andExpect(jsonPath("$.paths['/v1/fundings/{fundingId}/collection'].get.responses['200']"
                        + ".content['application/json'].schema['$ref']")
                        .value("#/components/schemas/FundingCollectionResponse"))
                .andExpect(jsonPath("$.paths['/v1/fundings/{fundingId}/collection/participations'].get"
                        + ".responses['200'].content['*/*'].schema['$ref']").value(Matchers.containsString("PageResponse")))
                .andExpect(jsonPath("$.components.schemas.FundingCollectionResponse.properties"
                        + ".achievementRate.description").value(Matchers.containsString("달성률")))
                .andExpect(jsonPath("$.components.schemas.CollectionParticipationResponse.properties"
                        + ".depositStatus.description").value(Matchers.containsString("MESSAGE_ONLY")));
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(CommonConfig.KST));
    }
}
