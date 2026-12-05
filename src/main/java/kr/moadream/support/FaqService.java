package kr.moadream.support;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
