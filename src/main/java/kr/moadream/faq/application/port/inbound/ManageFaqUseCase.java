package kr.moadream.faq.application.port.inbound;

import kr.moadream.faq.domain.Faq;

public interface ManageFaqUseCase {

    Faq registerFaq(String question, String answer);

    Faq updateFaq(String id, String question, String answer);

    Faq changeVisibility(String id, boolean visible);
}
