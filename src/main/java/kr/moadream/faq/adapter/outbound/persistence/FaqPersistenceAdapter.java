package kr.moadream.faq.adapter.outbound.persistence;

import java.util.List;
import kr.moadream.faq.application.port.outbound.FaqPort;
import kr.moadream.faq.domain.Faq;
import org.springframework.stereotype.Component;

@Component
class FaqPersistenceAdapter implements FaqPort {

    private final FaqJpaRepository repository;

    FaqPersistenceAdapter(FaqJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Faq> findVisibleInDisplayOrder() {
        return repository.findAllByVisibleTrueOrderByDisplayOrderAscIdAsc().stream()
                .map(FaqJpaEntity::toDomain)
                .toList();
    }
}
