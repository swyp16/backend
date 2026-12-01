package kr.moadream.support;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class FaqService {

    private final FaqRepository faqRepository;

    FaqService(FaqRepository faqRepository) {
        this.faqRepository = faqRepository;
    }

    @Transactional(readOnly = true)
    public List<FaqResponse> listFaqs() {
        return faqRepository.findAllByVisibleTrueOrderByDisplayOrderAscIdAsc().stream()
                .map(faq -> new FaqResponse(faq.getQuestion(), faq.getAnswer()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FaqAdminResponse> listAdminFaqs() {
        return faqRepository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional
    public FaqAdminResponse updateFaq(String id, String question, String answer) {
        if (question == null || question.isBlank() || answer == null || answer.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "질문과 답변을 모두 입력해 주세요.");
        }
        Faq faq = findFaqForUpdate(id);
        faq.updateContent(question, answer);
        return toAdminResponse(faq);
    }

    @Transactional
    public FaqAdminResponse hideFaq(String id) {
        Faq faq = findFaqForUpdate(id);
        faq.hide();
        return toAdminResponse(faq);
    }

    private Faq findFaqForUpdate(String id) {
        return faqRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "FAQ를 찾을 수 없습니다."));
    }

    private FaqAdminResponse toAdminResponse(Faq faq) {
        return new FaqAdminResponse(faq.getId(), faq.getQuestion(), faq.getAnswer(),
                faq.getDisplayOrder(), faq.isVisible());
    }
}
