package kr.moadream.funding.adapter.outbound.persistence;

import java.util.List;
import kr.moadream.funding.application.port.outbound.LoadBanksPort;
import kr.moadream.funding.domain.Bank;
import org.springframework.stereotype.Component;

@Component
class BankPersistenceAdapter implements LoadBanksPort {

    private final BankJpaRepository repository;

    BankPersistenceAdapter(BankJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Bank> loadAll() {
        return repository.findAllByOrderBySortOrderAsc().stream().map(BankJpaEntity::toDomain).toList();
    }

    @Override
    public boolean exists(String code) {
        return repository.existsByCode(code);
    }
}
