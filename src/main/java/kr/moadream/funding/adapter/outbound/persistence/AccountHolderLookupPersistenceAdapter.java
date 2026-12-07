package kr.moadream.funding.adapter.outbound.persistence;

import java.time.Instant;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import org.springframework.stereotype.Component;

@Component
class AccountHolderLookupPersistenceAdapter implements AccountHolderLookupRecordPort {

    private final AccountHolderLookupJpaRepository repository;

    AccountHolderLookupPersistenceAdapter(AccountHolderLookupJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public String saveVerified(AccountHolderLookup lookup) {
        return repository.save(AccountHolderLookupJpaEntity.verified(lookup)).getId();
    }

    @Override
    public void saveNotFound(String memberId, String bankCode) {
        repository.save(AccountHolderLookupJpaEntity.notFound(memberId, bankCode));
    }

    @Override
    public long countSince(String memberId, Instant since) {
        return repository.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, since);
    }
}
