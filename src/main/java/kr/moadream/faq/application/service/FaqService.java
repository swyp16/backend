package kr.moadream.faq.application.service;

import java.util.List;
import kr.moadream.faq.application.port.inbound.ListFaqsUseCase;
import kr.moadream.faq.application.port.outbound.FaqPort;
import kr.moadream.faq.domain.Faq;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FaqService implements ListFaqsUseCase {

    private final FaqPort faqs;

    FaqService(FaqPort faqs) {
        this.faqs = faqs;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Faq> listFaqs() {
        return faqs.findVisibleInDisplayOrder();
    }
}
