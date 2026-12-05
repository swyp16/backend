package kr.moadream.faq.application.port.outbound;

import java.util.List;
import java.util.Optional;
import kr.moadream.faq.domain.Faq;

public interface AdminFaqPort {

    List<Faq> findAllInDisplayOrder();

    Optional<Faq> findById(String id);

    Optional<Faq> findByIdForUpdate(String id);

    // 등록 트랜잭션이 끝날 때까지 다른 순서 할당을 직렬화한다.
    int reserveNextDisplayOrder();

    Faq insert(Faq faq);

    // findByIdForUpdate로 잠근 FAQ의 내용을 같은 트랜잭션에서 갱신한다.
    Faq update(Faq faq);
}
