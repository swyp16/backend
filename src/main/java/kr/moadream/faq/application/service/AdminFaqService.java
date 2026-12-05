package kr.moadream.faq.application.service;

import java.util.List;
import kr.moadream.faq.application.port.inbound.FaqNotFoundException;
import kr.moadream.faq.application.port.inbound.ManageFaqUseCase;
import kr.moadream.faq.application.port.inbound.ReadAdminFaqUseCase;
import kr.moadream.faq.application.port.outbound.AdminFaqPort;
import kr.moadream.faq.domain.Faq;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AdminFaqService implements ReadAdminFaqUseCase, ManageFaqUseCase {

    private final AdminFaqPort faqs;

    AdminFaqService(AdminFaqPort faqs) {
        this.faqs = faqs;
    }

    @Override
    public List<Faq> listAdminFaqs() {
        return faqs.findAllInDisplayOrder();
    }

    @Override
    public Faq getFaq(String id) {
        return faqs.findById(id).orElseThrow(FaqNotFoundException::new);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Faq registerFaq(String question, String answer) {
        int displayOrder = faqs.reserveNextDisplayOrder();
        return faqs.insert(Faq.register(question, answer, displayOrder));
    }

    @Override
    @Transactional
    public Faq updateFaq(String id, String question, String answer) {
        return faqs.update(findForUpdate(id).edit(question, answer));
    }

    @Override
    @Transactional
    public Faq changeVisibility(String id, boolean visible) {
        return faqs.update(findForUpdate(id).changeVisibility(visible));
    }

    private Faq findForUpdate(String id) {
        return faqs.findByIdForUpdate(id).orElseThrow(FaqNotFoundException::new);
    }
}
