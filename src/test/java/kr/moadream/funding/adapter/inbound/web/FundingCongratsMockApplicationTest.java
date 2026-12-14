package kr.moadream.funding.adapter.inbound.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

/** 계약(필드 이름·값·순서)을 고정한다. */
@SpringBootTest(properties = "app.admin.secret-key=mock-profile-test-key")
@AutoConfigureMockMvc
@ActiveProfiles("mock")
@Import(TestcontainersConfiguration.class)
class FundingCongratsMockApplicationTest {

    private static final String BASE = "/v1/fundings/gift/";

    @Autowired
    MockMvc mvc;

    @Test
    void 요약은_메시지_수와_작성자_이름을_준다() throws Exception {
        mvc.perform(get(BASE + "mock-gift-token-001/messages/summary"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"messageCount":3,"authorNames":["박지훈","탈퇴한 사용자","최민호"]}""",
                        JsonCompareMode.STRICT));
    }

    @Test
    void 메시지가_없으면_요약이_비어_있다() throws Exception {
        mvc.perform(get(BASE + "mock-gift-token-002/messages/summary"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"messageCount":0,"authorNames":[]}""", JsonCompareMode.STRICT));
    }

    @Test
    void 목록은_작성_일시_내림차순으로_준다() throws Exception {
        mvc.perform(get(BASE + "mock-gift-token-001/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(3))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.items[0].id").value("Mock0Msg0003"))
                .andExpect(jsonPath("$.items[0].read").value(false))
                .andExpect(jsonPath("$.items[1].authorName").value("탈퇴한 사용자"))
                .andExpect(jsonPath("$.items[2].id").value("Mock0Msg0001"));
    }

    @Test
    void 범위를_넘는_page는_빈_items를_준다() throws Exception {
        mvc.perform(get(BASE + "mock-gift-token-001/messages").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.totalCount").value(3));
    }

    @Test
    void 메시지가_없으면_목록이_비어_있다() throws Exception {
        mvc.perform(get(BASE + "mock-gift-token-002/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    void 준비_중이거나_없는_토큰은_404다() throws Exception {
        for (String token : new String[] {"mock-gift-token-wait", "unknown-token"}) {
            mvc.perform(get(BASE + token + "/messages/summary"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
            mvc.perform(get(BASE + token + "/messages"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @Test
    void 읽음_저장은_없는_메시지면_404다() throws Exception {
        mvc.perform(put(BASE + "mock-gift-token-001/messages/Mock0Msg9999/read"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
