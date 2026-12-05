package kr.moadream.faq.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import kr.moadream.faq.application.port.inbound.FaqNotFoundException;
import kr.moadream.faq.application.port.outbound.AdminFaqPort;
import kr.moadream.faq.domain.Faq;
import org.junit.jupiter.api.Test;

class AdminFaqServiceTest {

    private static final String ID = "000000000001";
    private static final Faq HIDDEN = new Faq(ID, "질문", "답변", 4, false, Instant.EPOCH);

    private final AdminFaqPort port = mock(AdminFaqPort.class);
    private final AdminFaqService service = new AdminFaqService(port);

    @Test
    void 관리자_목록과_상세는_숨긴_FAQ도_조회한다() {
        when(port.findAllInDisplayOrder()).thenReturn(List.of(HIDDEN));
        when(port.findById(ID)).thenReturn(Optional.of(HIDDEN));

        assertThat(service.listAdminFaqs()).containsExactly(HIDDEN);
        assertThat(service.getFaq(ID)).isEqualTo(HIDDEN);
    }

    @Test
    void 등록은_할당받은_표시_순서로_저장하고_저장_결과를_반환한다() {
        Faq draft = new Faq(null, "등록 질문", "등록 답변", 5, true, null);
        Faq saved = new Faq(ID, "등록 질문", "등록 답변", 5, true, Instant.EPOCH);
        when(port.reserveNextDisplayOrder()).thenReturn(5);
        when(port.insert(draft)).thenReturn(saved);

        assertThat(service.registerFaq("등록 질문", "등록 답변")).isEqualTo(saved);
    }

    @Test
    void 수정과_노출_변경은_잠근_FAQ의_변경_결과를_저장한다() {
        Faq edited = new Faq(ID, "새 질문", "새 답변", 4, false, Instant.EPOCH);
        Faq shown = new Faq(ID, "새 질문", "새 답변", 4, true, Instant.EPOCH);
        when(port.findByIdForUpdate(ID)).thenReturn(Optional.of(HIDDEN))
                .thenReturn(Optional.of(edited))
                .thenReturn(Optional.of(shown));
        when(port.update(edited)).thenReturn(edited);
        when(port.update(shown)).thenReturn(shown);

        assertThat(service.updateFaq(ID, "새 질문", "새 답변")).isEqualTo(edited);
        assertThat(service.changeVisibility(ID, true)).isEqualTo(shown);
        assertThat(service.changeVisibility(ID, false)).isEqualTo(edited);
    }

    @Test
    void 없는_FAQ의_상세와_변경은_예외로_처리한다() {
        when(port.findById(ID)).thenReturn(Optional.empty());
        when(port.findByIdForUpdate(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getFaq(ID)).isInstanceOf(FaqNotFoundException.class);
        assertThatThrownBy(() -> service.updateFaq(ID, "새 질문", "새 답변")).isInstanceOf(FaqNotFoundException.class);
        assertThatThrownBy(() -> service.changeVisibility(ID, false)).isInstanceOf(FaqNotFoundException.class);
        verify(port, never()).update(any());
    }

    @Test
    void 유효하지_않은_내용을_등록하거나_수정하지_않는다() {
        when(port.findByIdForUpdate(ID)).thenReturn(Optional.of(HIDDEN));

        assertThatThrownBy(() -> service.registerFaq(" ", "답변")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.updateFaq(ID, "질문", null)).isInstanceOf(IllegalArgumentException.class);
        verify(port, never()).insert(any());
        verify(port, never()).update(any());
    }
}
