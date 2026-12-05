package kr.moadream.faq.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(controllers = {FaqController.class, FaqMockController.class})
@ActiveProfiles("mock")
class FaqMockControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationContext context;

    @Test
    void mock_프로필은_같은_공개_경로에서_카탈로그를_반환한다() throws Exception {
        assertThat(context.getBeansOfType(DataSource.class)).isEmpty();
        assertThat(context.getBeansOfType(PlatformTransactionManager.class)).isEmpty();

        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json(JsonMapper.builder().build().writeValueAsString(FaqCatalog.FAQS),
                        JsonCompareMode.STRICT));
    }

    @Test
    void mock_프로필에도_관리자_FAQ_경로가_등록되지_않는다() throws Exception {
        mvc.perform(get("/v1/admin/faqs")).andExpect(status().isNotFound());
    }
}
