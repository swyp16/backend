package kr.moadream.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.util.List;
import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FaqControllerTest {

    private static final String FAQ_ID = "000000000010";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    EntityManager entityManager;

    @Autowired
    FaqService faqService;

    @Test
    @Transactional
    void 비로그인_요청은_DB의_FAQ를_표시_순서와_ID_순으로_반환한다() throws Exception {
        List<FaqResponse> drafts = FaqCatalog.FAQS;
        for (int index = drafts.size() - 1; index >= 0; index--) {
            FaqResponse draft = drafts.get(index);
            int displayOrder = (drafts.size() - 1 - index) / 2;
            insertFaq("00000000000" + index, draft, displayOrder);
        }

        List<FaqResponse> expected = List.of(
                drafts.get(4), drafts.get(5), drafts.get(2), drafts.get(3), drafts.get(0), drafts.get(1));

        assertPublicFaqs(expected);
    }

    @Test
    @Transactional
    void 문구를_수정하면_표시_순서를_유지하고_공개_조회에_반영한다() throws Exception {
        insertFaq(FAQ_ID, FaqCatalog.FAQS.getFirst(), 7);
        FaqResponse updated = new FaqResponse("수정한 질문", "수정한 답변");

        assertThat(faqService.updateFaq(FAQ_ID, updated.question(), updated.answer()))
                .isEqualTo(new FaqAdminResponse(FAQ_ID, updated.question(), updated.answer(), 7, true));
        entityManager.flush();
        entityManager.clear();

        assertThat(jdbc.queryForObject("SELECT display_order FROM faqs WHERE id = ?", Integer.class, FAQ_ID))
                .isEqualTo(7);
        assertPublicFaqs(List.of(updated));
    }

    @Test
    @Transactional
    void 숨긴_FAQ는_DB와_관리자_목록에_남고_공개_조회에서_빠진다() throws Exception {
        FaqResponse draft = FaqCatalog.FAQS.getFirst();
        insertFaq(FAQ_ID, draft, 7);

        FaqAdminResponse hidden = new FaqAdminResponse(FAQ_ID, draft.question(), draft.answer(), 7, false);
        assertThat(faqService.hideFaq(FAQ_ID)).isEqualTo(hidden);
        entityManager.flush();
        entityManager.clear();

        assertThat(jdbc.queryForObject("SELECT visible FROM faqs WHERE id = ?", Boolean.class, FAQ_ID))
                .isFalse();
        assertThat(faqService.listAdminFaqs()).containsExactly(hidden);
        assertPublicFaqs(List.of());
    }

    @Test
    void 공백_질문과_공백_답변을_거절한다() {
        assertThatThrownBy(() -> faqService.updateFaq(FAQ_ID, " \t", "답변"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> faqService.updateFaq(FAQ_ID, "질문", ""))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void 존재하지_않는_FAQ의_수정과_숨김을_거절한다() {
        assertThatThrownBy(() -> faqService.updateFaq(FAQ_ID, "질문", "답변"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> faqService.hideFaq(FAQ_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void 공개_FAQ_경로에는_등록_요청을_처리하는_메서드가_없다() throws Exception {
        mvc.perform(post("/v1/support/faqs"))
                .andExpect(status().isMethodNotAllowed());
    }

    private void insertFaq(String id, FaqResponse draft, int displayOrder) {
        jdbc.update("""
                INSERT INTO faqs (id, created_at, updated_at, question, answer, display_order)
                VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, ?, ?)
                """, id, draft.question(), draft.answer(), displayOrder);
    }

    private void assertPublicFaqs(List<FaqResponse> expected) throws Exception {
        mvc.perform(get("/v1/support/faqs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json(JsonMapper.builder().build().writeValueAsString(expected),
                        JsonCompareMode.STRICT));
    }
}
