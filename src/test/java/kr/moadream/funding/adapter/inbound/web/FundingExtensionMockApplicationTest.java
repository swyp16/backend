package kr.moadream.funding.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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
import org.springframework.test.web.servlet.ResultActions;

/** 설명에 적은 mock 입력값대로 화면 분기가 나오는지 고정한다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class FundingExtensionMockApplicationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void 진행_중인_내_펀딩은_보낸_마감일에서_7일_늘어난다() throws Exception {
        extend("Mock0Fund001").andExpect(status().isOk()).andExpect(content().json("""
                {"fundingId":"Mock0Fund001","previousEndDate":"2026-12-20","endDate":"2026-12-27",
                 "remainingExtensionCount":2}""", JsonCompareMode.STRICT));
        extend("Mock0Fund013").andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingExtensionCount").value(0));
    }

    @Test
    void 횟수를_다_썼거나_진행_중이_아니면_409이고_모르는_펀딩은_404다() throws Exception {
        extend("Mock0Fund014").andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("FUNDING_EXTEND_LIMIT_EXCEEDED"));
        for (String fundingId : new String[] {"Mock0Fund003", "Mock0Fund004", "Mock0Fund005"}) {
            extend(fundingId).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("FUNDING_EXTEND_NOT_ALLOWED"));
        }
        // Mock0Fund002 는 mock 회원이 참여한 다른 사람의 펀딩이다.
        for (String fundingId : new String[] {"Mock0Fund002", "NoSuchFund01"}) {
            extend(fundingId).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @Test
    void 마감일이_없으면_400이고_Swagger에_노출된다() throws Exception {
        mvc.perform(post("/v1/fundings/{fundingId}/extension", "Mock0Fund001")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/v1/fundings/{fundingId}/extension'].post.responses['409']").exists());
    }

    @Test
    void 범위를_벗어난_마감일은_500이_아니라_409다() throws Exception {
        mvc.perform(post("/v1/fundings/{fundingId}/extension", "Mock0Fund001")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"endDate\":\"%s\"}".formatted(LocalDate.MAX)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("FUNDING_EXTEND_NOT_ALLOWED"));
    }

    private ResultActions extend(String fundingId) throws Exception {
        return mvc.perform(post("/v1/fundings/{fundingId}/extension", fundingId)
                .contentType(MediaType.APPLICATION_JSON).content("{\"endDate\":\"2026-12-20\"}"));
    }
}
