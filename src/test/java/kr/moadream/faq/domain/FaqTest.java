package kr.moadream.faq.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class FaqTest {

    @Test
    void 내용_수정은_식별자와_표시_순서와_숨김_상태를_보존한다() {
        Faq hidden = new Faq("000000000001", "기존 질문", "기존 답변", 3, false, Instant.EPOCH);

        assertThat(hidden.edit("새 질문", "새 답변"))
                .isEqualTo(new Faq(hidden.id(), "새 질문", "새 답변", 3, false, Instant.EPOCH));
    }

    @Test
    void 새_FAQ를_숨기고_재노출해도_내용과_순서는_바뀌지_않는다() {
        Faq draft = Faq.register("질문", "답변", 2);
        Faq hidden = draft.changeVisibility(false);

        assertThat(draft.visible()).isTrue();
        assertThat(hidden).isEqualTo(new Faq(null, "질문", "답변", 2, false, null));
        assertThat(hidden.changeVisibility(true)).isEqualTo(draft);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " \t")
    void 등록과_수정은_질문과_답변을_필수로_받는다(String missing) {
        Faq draft = Faq.register("질문", "답변", 0);

        assertThatThrownBy(() -> Faq.register(missing, "답변", 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Faq.register("질문", missing, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> draft.edit(missing, "답변")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> draft.edit("질문", missing)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 등록과_수정은_최대_길이까지만_허용한다() {
        String question = "가".repeat(Faq.QUESTION_MAX_LENGTH);
        String answer = "나".repeat(Faq.ANSWER_MAX_LENGTH);
        Faq draft = Faq.register(question, answer, 0);

        assertThat(draft.edit(question, answer)).isEqualTo(draft);
        assertThatThrownBy(() -> Faq.register(question + "가", answer, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Faq.register(question, answer + "나", 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> draft.edit(question + "가", answer)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> draft.edit(question, answer + "나")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 등록은_음수_표시_순서를_거절한다() {
        assertThatThrownBy(() -> Faq.register("질문", "답변", -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
