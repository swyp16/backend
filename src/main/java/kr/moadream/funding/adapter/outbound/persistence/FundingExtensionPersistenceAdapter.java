package kr.moadream.funding.adapter.outbound.persistence;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import kr.moadream.funding.application.port.outbound.FundingExtensionPort;
import org.springframework.stereotype.Repository;

@Repository
class FundingExtensionPersistenceAdapter implements FundingExtensionPort {

    private final FundingJpaRepository fundings;

    FundingExtensionPersistenceAdapter(FundingJpaRepository fundings) {
        this.fundings = fundings;
    }

    @Override
    public Optional<Target> lock(String fundingId) {
        return fundings.findLockedById(fundingId).map(FundingJpaEntity::extensionTarget);
    }

    @Override
    public void extend(String fundingId, LocalDate endDate, Instant deadlineAt) {
        fundings.findById(fundingId).orElseThrow().extend(endDate, deadlineAt);
    }
}
