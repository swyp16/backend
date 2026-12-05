package kr.moadream.faq.application.port.outbound;

import java.util.List;
import kr.moadream.faq.domain.Faq;

public interface FaqPort {

    List<Faq> findVisibleInDisplayOrder();
}
