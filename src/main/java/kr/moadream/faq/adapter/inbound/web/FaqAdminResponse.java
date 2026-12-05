package kr.moadream.faq.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.faq.domain.Faq;

record FaqAdminResponse(String id, String question, String answer, int displayOrder, boolean visible, Instant updatedAt) {

    static FaqAdminResponse from(Faq faq) {
        return new FaqAdminResponse(faq.id(), faq.question(), faq.answer(), faq.displayOrder(), faq.visible(),
                faq.updatedAt());
    }
}
