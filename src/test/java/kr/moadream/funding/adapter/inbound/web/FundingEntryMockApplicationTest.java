package kr.moadream.funding.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.Policy;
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
class FundingEntryMockApplicationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void 공유_링크는_펀딩마다_화면이_정해져_있다() throws Exception {
        link("Mock0Fund001", """
                {"fundingId":"Mock0Fund001","result":"DETAIL","role":"OWNER","status":"IN_PROGRESS"}""");
        link("Mock0Fund002", """
                {"fundingId":"Mock0Fund002","result":"DETAIL","role":"GUEST","status":"IN_PROGRESS"}""");
        link("Mock0Fund012", """
                {"fundingId":"Mock0Fund012","result":"PARTICIPATION_CLOSED","role":"GUEST",
                 "status":"PARTICIPATION_CLOSED"}""");
        link("Mock0Fund006", """
                {"fundingId":"Mock0Fund006","result":"ENDED_DETAIL","role":"GUEST","status":"ACHIEVED"}""");
        link("Unknown00001", """
                {"fundingId":null,"result":"CODE_REQUIRED","role":null,"status":null}""");
    }

    @Test
    void 참여코드는_대소문자를_가리지_않고_결과로_화면을_나눈다() throws Exception {
        code("{\"code\":\"moa001\"}").andExpect(status().isOk()).andExpect(content().json("""
                {"fundingId":"Mock0Fund002","result":"DETAIL","role":"GUEST","status":"IN_PROGRESS"}""",
                JsonCompareMode.STRICT));
        code("{\"code\":\"MOA002\",\"fundingId\":\"Mock0Fund012\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("PARTICIPATION_CLOSED"));
        code("{\"code\":\"MOA003\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("CLOSED"))
                .andExpect(jsonPath("$.status").value("ACHIEVED"));
    }

    @Test
    void 틀린_코드와_링크의_펀딩과_다른_코드는_A04_E다() throws Exception {
        for (String body : new String[] {"{\"code\":\"ZZZ999\"}", "{\"code\":\"AB-1\"}",
            "{\"code\":\"MOA001\",\"fundingId\":\"Mock0Fund006\"}"}) {
            code(body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("PARTICIPATION_CODE_INVALID"));
        }
    }

    @Test
    void LOCKED는_잠금_응답과_남은_시간을_준다() throws Exception {
        String seconds = Long.toString(Policy.PARTICIPATION_CODE_LOCK.toSeconds());
        code("{\"code\":\"locked\"}").andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", seconds))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("PARTICIPATION_CODE_LOCKED"))
                .andExpect(jsonPath("$.remainingSeconds").value(Policy.PARTICIPATION_CODE_LOCK.toSeconds()));
    }

    private void link(String fundingId, String expected) throws Exception {
        mvc.perform(get("/v1/fundings/{fundingId}/entry", fundingId))
                .andExpect(status().isOk())
                .andExpect(content().json(expected, JsonCompareMode.STRICT));
    }

    private ResultActions code(String body) throws Exception {
        return mvc.perform(post("/v1/fundings/participation-code")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
