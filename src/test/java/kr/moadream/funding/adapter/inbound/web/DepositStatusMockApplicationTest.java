package kr.moadream.funding.adapter.inbound.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.test.web.servlet.ResultActions;

/** 설명에 적은 mock 입력값대로 화면 분기가 나오는지 고정한다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class DepositStatusMockApplicationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void 확인_대기를_확인_완료로_바꾸면_모인_금액이_늘고_확인_대기가_줄어든다() throws Exception {
        change("Mock0Fund001", "Mock0Part001", "CONFIRMED").andExpect(status().isOk()).andExpect(content().json("""
                {"participationId":"Mock0Part001","participantName":"박서준","depositStatus":"CONFIRMED",
                 "confirmedAmount":117000,"achievementRate":61,"pendingCount":1,"pendingAmount":20000,"confirmedCount":3,
                 "fundingStatus":"IN_PROGRESS"}""", JsonCompareMode.STRICT));
    }

    @Test
    void 확인_대기를_미입금으로_바꾸면_모인_금액은_그대로다() throws Exception {
        change("Mock0Fund001", "Mock0Part002", "UNPAID").andExpect(status().isOk())
                .andExpect(jsonPath("$.depositStatus").value("UNPAID"))
                .andExpect(jsonPath("$.confirmedAmount").value(87000))
                .andExpect(jsonPath("$.pendingCount").value(1))
                .andExpect(jsonPath("$.pendingAmount").value(30000));
    }

    @Test
    void 미입금은_확인_완료로_되돌릴_수_있다() throws Exception {
        change("Mock0Fund001", "Mock0Part005", "CONFIRMED").andExpect(status().isOk())
                .andExpect(jsonPath("$.participantName").value("한지민"))
                .andExpect(jsonPath("$.confirmedAmount").value(97000))
                .andExpect(jsonPath("$.pendingCount").value(2));
    }

    @Test
    void 이미_그_상태면_바꾸지_않고_지금_값을_돌려준다() throws Exception {
        change("Mock0Fund001", "Mock0Part003", "CONFIRMED").andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedAmount").value(87000));
        change("Mock0Fund001", "Mock0Part005", "UNPAID").andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedAmount").value(87000));
    }

    @Test
    void 확인_완료를_미입금으로_바꾸거나_메시지만_남긴_건을_바꾸면_409다() throws Exception {
        change("Mock0Fund001", "Mock0Part003", "UNPAID").andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("DEPOSIT_STATUS_CHANGE_NOT_ALLOWED"));
        for (String decision : new String[] {"CONFIRMED", "UNPAID"}) {
            change("Mock0Fund001", "Mock0Part004", decision).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("DEPOSIT_STATUS_CHANGE_NOT_ALLOWED"));
        }
    }

    @Test
    void 끝난_펀딩의_남은_확인_대기_건도_바꿀_수_있고_펀딩_상태는_그대로다() throws Exception {
        change("Mock0Fund004", "Mock0Part009", "CONFIRMED").andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedAmount").value(150000))
                .andExpect(jsonPath("$.pendingCount").value(0))
                .andExpect(jsonPath("$.fundingStatus").value("FAILED"));
    }

    @Test
    void 모르는_펀딩과_그_펀딩의_것이_아닌_참여_내역은_404다() throws Exception {
        change("NoSuchFund01", "Mock0Part001", "CONFIRMED").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        change("Mock0Fund001", "Mock0Part009", "CONFIRMED").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private ResultActions change(String fundingId, String participationId, String decision) throws Exception {
        return mvc.perform(patch("/v1/fundings/{fundingId}/participations/{participationId}/deposit-status",
                fundingId, participationId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"depositStatus\":\"%s\"}".formatted(decision)));
    }

    @Test
    void Swagger에_응답_코드와_필드_설명이_노출된다() throws Exception {
        String path = "$.paths['/v1/fundings/{fundingId}/participations/{participationId}/deposit-status'].patch";
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(path + ".responses['409']").exists())
                .andExpect(jsonPath(path + ".responses['404'].description").value(containsString("MEMBER_NOT_FOUND")))
                .andExpect(jsonPath("$.components.schemas.ChangeDepositStatusResponse.properties"
                        + ".fundingStatus.description").value(containsString("ACHIEVED")));
    }
}
