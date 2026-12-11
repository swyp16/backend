package kr.moadream.faq.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import kr.moadream.TestcontainersConfiguration;
import kr.moadream.faq.application.port.inbound.ManageFaqUseCase;
import kr.moadream.faq.application.port.inbound.ReadAdminFaqUseCase;
import kr.moadream.faq.domain.Faq;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.admin.secret-key=")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FaqControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ManageFaqUseCase manageFaqs;

    @Autowired
    ReadAdminFaqUseCase adminFaqs;

    @Test
    @Transactional
    void 비로그인_요청은_노출된_FAQ만_표시_순서와_ID_순으로_반환한다() throws Exception {
        String hiddenId = "000000000010";
        insertFaq("000000000003", "두 번째 질문", "두 번째 답변", 2, true);
        insertFaq("000000000001", "세 번째 질문", "세 번째 답변", 7, true);
        insertFaq("000000000002", "첫 번째 질문", "첫 번째 답변", 2, true);
        insertFaq(hiddenId, "숨긴 질문", "숨긴 답변", 0, false);

        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        [
                            {"question": "첫 번째 질문", "answer": "첫 번째 답변"},
                            {"question": "두 번째 질문", "answer": "두 번째 답변"},
                            {"question": "세 번째 질문", "answer": "세 번째 답변"}
                        ]
                        """, JsonCompareMode.STRICT));
        assertThat(jdbc.queryForObject("SELECT visible FROM faqs WHERE id = ?", Boolean.class, hiddenId))
                .isFalse();
    }

    @Test
    void 데이터가_없는_DB에서는_빈_배열을_반환한다() throws Exception {
        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @Test
    void 허용_Origin을_설정하지_않으면_다른_Origin의_요청을_막는다() throws Exception {
        mvc.perform(get("/v1/support/faqs").header(HttpHeaders.ORIGIN, "https://front.example.com"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void 공개_FAQ_경로에는_등록_요청을_처리하는_메서드가_없다() throws Exception {
        mvc.perform(post("/v1/support/faqs"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/support/faqs").with(jwt()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    @Transactional
    void 등록한_FAQ는_수정과_숨김과_재노출이_공개_조회에_반영된다() throws Exception {
        Faq registered = manageFaqs.registerFaq("첫 질문", "첫 답변");
        assertThat(registered.id()).matches("[0-9A-Za-z]{12}");
        assertThat(registered.updatedAt()).isNotNull();
        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"question":"첫 질문","answer":"첫 답변"}]
                        """, JsonCompareMode.STRICT));

        manageFaqs.updateFaq(registered.id(), "수정한 질문", "수정한 답변");
        Faq hidden = manageFaqs.changeVisibility(registered.id(), false);
        assertThat(adminFaqs.getFaq(registered.id())).isEqualTo(hidden);
        assertThat(adminFaqs.listAdminFaqs()).containsExactly(hidden);
        assertThat(hidden.displayOrder()).isEqualTo(registered.displayOrder());
        assertThat(hidden.visible()).isFalse();
        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]", JsonCompareMode.STRICT));

        manageFaqs.changeVisibility(registered.id(), true);
        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"question":"수정한 질문","answer":"수정한 답변"}]
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void 키가_설정되지_않으면_헤더를_보내도_관리자_FAQ를_호출할_수_없다() throws Exception {
        mvc.perform(get("/v1/admin/faqs").header("X-Backoffice-Secret-Key", "unconfigured-test-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(post("/v1/admin/faqs"))
                .andExpect(status().isUnauthorized());
    }

    private void insertFaq(String id, String question, String answer, int displayOrder, boolean visible) {
        jdbc.update("""
                INSERT INTO faqs (id, created_at, updated_at, question, answer, display_order, visible)
                VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, ?, ?, ?)
                """, id, question, answer, displayOrder, visible);
    }
}
