package kr.moadream.faq.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import kr.moadream.faq.domain.Faq;
import org.junit.jupiter.api.Test;

class FaqServiceTest {

    @Test
    void 공개_조회_포트의_FAQ를_순서와_내용을_유지해_반환한다() {
        Faq first = new Faq("000000000002", "첫 질문", "첫 답변", 2, true, Instant.EPOCH);
        Faq second = new Faq("000000000001", "다음 질문", "다음 답변", 8, true, Instant.EPOCH);
        FaqService service = new FaqService(() -> List.of(first, second));

        assertThat(service.listFaqs()).containsExactly(first, second);
    }

    @Test
    void 공개_조회_포트의_결과가_없으면_빈_목록을_반환한다() {
        FaqService service = new FaqService(List::of);

        assertThat(service.listFaqs()).isEmpty();
    }
}
