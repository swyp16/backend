package kr.moadream.faq.application.port.inbound;

import java.util.List;
import kr.moadream.faq.domain.Faq;

public interface ReadAdminFaqUseCase {

    List<Faq> listAdminFaqs();

    Faq getFaq(String id);
}
