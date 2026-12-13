package kr.moadream.funding.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

/** 설명에 적은 mock 입력값대로 화면 분기가 나오는지 고정한다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class FundingCancellationMockApplicationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void 진행_중인_내_펀딩과_개설_mock이_준_펀딩은_취소된다() throws Exception {
        for (String fundingId : new String[] {"Mock0Fund001", "Mock0Fund013", "Mock0Fund014"}) {
            mvc.perform(post("/v1/fundings/{fundingId}/cancel", fundingId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.fundingId").value(fundingId))
                    .andExpect(jsonPath("$.status").value("CANCELED"))
                    .andExpect(jsonPath("$.canceledAt").isString());
        }
    }

    @Test
    void 이미_취소한_펀딩은_처음_취소한_시각을_돌려준다() throws Exception {
        mvc.perform(post("/v1/fundings/{fundingId}/cancel", "Mock0Fund005"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"fundingId":"Mock0Fund005","status":"CANCELED","canceledAt":"2026-11-20T05:30:00.000000Z"}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void 끝난_펀딩은_409이고_모르는_펀딩은_404다() throws Exception {
        for (String fundingId : new String[] {"Mock0Fund003", "Mock0Fund004"}) {
            mvc.perform(post("/v1/fundings/{fundingId}/cancel", fundingId))
                    .andExpect(status().isConflict())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("FUNDING_CANCEL_NOT_ALLOWED"));
        }
        // Mock0Fund002 는 mock 회원이 참여한 다른 사람의 펀딩이다.
        for (String fundingId : new String[] {"Mock0Fund002", "NoSuchFund01"}) {
            mvc.perform(post("/v1/fundings/{fundingId}/cancel", fundingId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @Test
    void Swagger에_노출된다() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/v1/fundings/{fundingId}/cancel'].post.responses['409']").exists());
    }
}
