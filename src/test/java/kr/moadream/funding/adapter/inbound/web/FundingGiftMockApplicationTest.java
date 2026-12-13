package kr.moadream.funding.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 계약(필드 이름·값·순서)을 고정한다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class FundingGiftMockApplicationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void 상품이_둘인_친구_몰래_펀딩의_선물을_공개한다() throws Exception {
        mvc.perform(get("/v1/fundings/gift/mock-gift-token-001"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"result":"REVEALED","recipientName":"이서연","friendCount":10,
                         "mainItem":{"name":"35mm 자동 필름 카메라","storeName":"예시몰",
                                     "imageUrl":"https://example.com/images/products/mock-fund-010.jpg"},
                         "otherItemNames":["필름 3롤 세트"],"ownerName":"김유나"}""", JsonCompareMode.STRICT));
    }

    @Test
    void 내_위시_펀딩은_받는_사람과_개설자가_같다() throws Exception {
        mvc.perform(get("/v1/fundings/gift/mock-gift-token-002"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"result":"REVEALED","recipientName":"김유나","friendCount":7,
                         "mainItem":{"name":"노이즈캔슬링 무선 헤드폰","storeName":"예시몰","imageUrl":null},
                         "otherItemNames":[],"ownerName":"김유나"}""", JsonCompareMode.STRICT));
    }

    @Test
    void 목표를_이루기_전이면_준비_중이고_나머지는_비어_있다() throws Exception {
        mvc.perform(get("/v1/fundings/gift/mock-gift-token-wait"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"result":"NOT_READY","recipientName":null,"friendCount":0,
                         "mainItem":null,"otherItemNames":[],"ownerName":null}""", JsonCompareMode.STRICT));
    }

    @Test
    void 없는_토큰은_404다() throws Exception {
        mvc.perform(get("/v1/fundings/gift/unknown-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void API_문서에_경로와_result_값이_있다() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode docs = JsonMapper.builder().build().readTree(body);

        assertThat(docs.at("/paths/~1v1~1fundings~1gift~1{giftToken}/get").isMissingNode()).isFalse();
        JsonNode result = docs.at("/components/schemas/FundingGiftResponse/properties/result");
        assertThat(result.path("enum").values().stream().map(JsonNode::asString).toList())
                .containsExactly("REVEALED", "NOT_READY");
        assertThat(result.path("description").asString()).contains("준비 중");
    }
}
