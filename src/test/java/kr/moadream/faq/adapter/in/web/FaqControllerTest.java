package kr.moadream.faq.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FaqControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @Transactional
    void 비로그인_요청은_노출된_FAQ만_표시_순서와_ID_순으로_반환한다() throws Exception {
        List<FaqResponse> drafts = FaqCatalog.FAQS;
        for (int index = drafts.size() - 1; index >= 0; index--) {
            FaqResponse draft = drafts.get(index);
            int displayOrder = (drafts.size() - 1 - index) / 2;
            insertFaq("00000000000" + index, draft, displayOrder, true);
        }
        String hiddenId = "000000000010";
        insertFaq(hiddenId, new FaqResponse("숨긴 질문", "숨긴 답변"), 0, false);

        List<FaqResponse> expected = List.of(
                drafts.get(4), drafts.get(5), drafts.get(2), drafts.get(3), drafts.get(0), drafts.get(1));
        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json(JsonMapper.builder().build().writeValueAsString(expected),
                        JsonCompareMode.STRICT));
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
    void 공개_FAQ_경로에는_등록_요청을_처리하는_메서드가_없다() throws Exception {
        mvc.perform(post("/v1/support/faqs"))
                .andExpect(status().isMethodNotAllowed());
    }

    private void insertFaq(String id, FaqResponse draft, int displayOrder, boolean visible) {
        jdbc.update("""
                INSERT INTO faqs (id, created_at, updated_at, question, answer, display_order, visible)
                VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, ?, ?, ?)
                """, id, draft.question(), draft.answer(), displayOrder, visible);
    }
}
