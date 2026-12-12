package kr.moadream.funding.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 계약(필드 이름·값·순서)을 고정한다. 지금은 UTC 12/10 16:00, KST 12/11 01:00 이라 마감일은 KST 12/11 기준이다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class MyActivityMockApplicationTest {

    @TestBean
    Clock clock;

    @Autowired
    MockMvc mvc;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2026-12-10T16:00:00Z"), ZoneOffset.UTC);
    }

    @Test
    void 내가_연_펀딩() throws Exception {
        mvc.perform(get("/v1/fundings/me/opened"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"items":[
                          {"id":"Mock0Fund001","title":"지윤 생일 선물",
                           "imageUrl":"https://example.com/images/products/mock-fund-001.jpg",
                           "status":"IN_PROGRESS","endDate":"2026-12-15","goalAmount":189000,"confirmedAmount":87000},
                          {"id":"Mock0Fund003","title":"내 생일 위시 · 무선 헤드폰","imageUrl":null,
                           "status":"ACHIEVED","endDate":"2026-12-05","goalAmount":389000,"confirmedAmount":389000},
                          {"id":"Mock0Fund004","title":"동아리 선배 졸업 선물","imageUrl":null,
                           "status":"FAILED","endDate":"2026-11-30","goalAmount":300000,"confirmedAmount":120000},
                          {"id":"Mock0Fund005","title":"팀장님 출산 선물","imageUrl":null,
                           "status":"CANCELED","endDate":"2026-11-25","goalAmount":200000,"confirmedAmount":50000}
                        ],"page":0,"size":20,"totalCount":4,"hasNext":false}""", JsonCompareMode.STRICT));
    }

    @Test
    void 참여한_펀딩() throws Exception {
        mvc.perform(get("/v1/fundings/me/participated"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"items":[
                          {"id":"Mock0Fund002","title":"민호의 캠핑 의자",
                           "imageUrl":"https://example.com/images/products/mock-fund-002.jpg",
                           "status":"IN_PROGRESS","endDate":"2026-12-19","goalAmount":120000,"confirmedAmount":86000,
                           "myAmount":30000,"depositStatus":"PENDING"},
                          {"id":"Mock0Fund006","title":"수아 졸업 선물","imageUrl":null,
                           "status":"ACHIEVED","endDate":"2026-12-08","goalAmount":150000,"confirmedAmount":150000,
                           "myAmount":20000,"depositStatus":"CONFIRMED"},
                          {"id":"Mock0Fund007","title":"현우 집들이 선물","imageUrl":null,
                           "status":"IN_PROGRESS","endDate":"2026-12-13","goalAmount":200000,"confirmedAmount":80000,
                           "myAmount":15000,"depositStatus":"UNPAID"},
                          {"id":"Mock0Fund008","title":"서연 생일 축하","imageUrl":null,
                           "status":"IN_PROGRESS","endDate":"2026-12-11","goalAmount":100000,"confirmedAmount":62000,
                           "myAmount":null,"depositStatus":"MESSAGE_ONLY"},
                          {"id":"Mock0Fund009","title":"지훈 취업 축하 선물","imageUrl":null,
                           "status":"FAILED","endDate":"2026-11-28","goalAmount":200000,"confirmedAmount":70000,
                           "myAmount":10000,"depositStatus":"CONFIRMED"}
                        ],"page":0,"size":20,"totalCount":5,"hasNext":false}""", JsonCompareMode.STRICT));
    }

    @Test
    void 받은_선물() throws Exception {
        mvc.perform(get("/v1/fundings/me/received"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"items":[
                          {"id":"Mock0Fund003","arrivedAt":"2026-12-06T03:00:00.000000Z","productName":"노이즈캔슬링 무선 헤드폰",
                           "imageUrl":null,"productCount":1,"friendCount":7},
                          {"id":"Mock0Fund010","arrivedAt":"2026-11-22T03:00:00.000000Z","productName":"35mm 자동 필름 카메라",
                           "imageUrl":"https://example.com/images/products/mock-fund-010.jpg",
                           "productCount":2,"friendCount":10},
                          {"id":"Mock0Fund011","arrivedAt":"2026-10-03T03:00:00.000000Z","productName":"무드 조명 스탠드",
                           "imageUrl":null,"productCount":1,"friendCount":5}
                        ],"page":0,"size":20,"totalCount":3,"hasNext":false}""", JsonCompareMode.STRICT));
    }

    @Test
    void page와_size로_고정_목록을_자른다() throws Exception {
        mvc.perform(get("/v1/fundings/me/participated").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains("Mock0Fund007", "Mock0Fund008")))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalCount").value(5))
                .andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/v1/fundings/me/opened").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void 설명대로_page_1이면_탭마다_빈_목록이고_totalCount는_그대로다() throws Exception {
        String[][] tabs = {{"opened", "4"}, {"participated", "5"}, {"received", "3"}};
        for (String[] tab : tabs) {
            mvc.perform(get("/v1/fundings/me/" + tab[0]).param("page", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isEmpty())
                    .andExpect(jsonPath("$.totalCount").value(Integer.parseInt(tab[1])))
                    .andExpect(jsonPath("$.hasNext").value(false));
        }
    }

    @Test
    void API_문서는_탭마다_다른_항목_스키마를_가리킨다() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode docs = JsonMapper.builder().build().readTree(body);
        JsonNode schemas = docs.at("/components/schemas");

        assertThat(itemSchema(docs, "/v1/fundings/me/opened")).isEqualTo("OpenedFundingResponse");
        assertThat(itemSchema(docs, "/v1/fundings/me/participated")).isEqualTo("ParticipatedFundingResponse");
        assertThat(itemSchema(docs, "/v1/fundings/me/received")).isEqualTo("ReceivedGiftResponse");
        assertThat(schemas.at("/OpenedFundingResponse/properties/status/$ref").asString())
                .isEqualTo("#/components/schemas/FundingCardStatus");
        assertThat(schemas.at("/ParticipatedFundingResponse/properties/depositStatus/$ref").asString())
                .isEqualTo("#/components/schemas/DepositStatus");
        assertThat(schemas.at("/FundingCardStatus/enum").size()).isEqualTo(4);
        assertThat(schemas.at("/DepositStatus/enum").size()).isEqualTo(4);
    }

    @Test
    void mock_API_문서에는_로그인_시작이_없다() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode paths = JsonMapper.builder().build().readTree(body).path("paths");

        assertThat(paths.has("/v1/auth/oauth2/{provider}")).isFalse();
        assertThat(paths.has("/v1/fundings/me/opened")).isTrue();
        assertThat(paths.has("/v1/fundings/me/participated")).isTrue();
        assertThat(paths.has("/v1/fundings/me/received")).isTrue();
    }

    /** 경로의 200 응답(PageResponse) 스키마에서 items 항목이 가리키는 스키마 이름. */
    private static String itemSchema(JsonNode docs, String path) {
        JsonNode content = docs.path("paths").path(path).path("get").path("responses").path("200").path("content");
        String pageRef = content.values().iterator().next().at("/schema/$ref").asString();
        String pageName = pageRef.substring(pageRef.lastIndexOf('/') + 1);
        String itemRef = docs.at("/components/schemas/" + pageName + "/properties/items/items/$ref").asString();
        return itemRef.substring(itemRef.lastIndexOf('/') + 1);
    }
}
