package kr.moadream.funding.adapter.outbound.persistence;

import java.time.Instant;
import java.util.Optional;
import kr.moadream.funding.application.port.outbound.FundingCancellationPort;
import org.springframework.stereotype.Repository;

@Repository
class FundingCancellationPersistenceAdapter implements FundingCancellationPort {

    private final FundingJpaRepository fundings;

    FundingCancellationPersistenceAdapter(FundingJpaRepository fundings) {
        this.fundings = fundings;
    }

    @Override
    public Optional<Target> lock(String fundingId) {
        return fundings.findLockedById(fundingId).map(FundingJpaEntity::cancellationTarget);
    }

    @Override
    public void cancel(String fundingId, Instant canceledAt) {
        fundings.findById(fundingId).orElseThrow().cancel(canceledAt);
    }
}
