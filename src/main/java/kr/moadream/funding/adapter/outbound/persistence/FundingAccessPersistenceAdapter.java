package kr.moadream.funding.adapter.outbound.persistence;

import kr.moadream.funding.application.port.outbound.FundingAccessPort;
import org.springframework.stereotype.Component;

@Component
class FundingAccessPersistenceAdapter implements FundingAccessPort {

    private final FundingAccessJpaRepository repository;

    FundingAccessPersistenceAdapter(FundingAccessJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean hasAccess(String memberId, String fundingId) {
        return repository.existsByMemberIdAndFundingId(memberId, fundingId);
    }

    @Override
    public void grant(String memberId, String fundingId) {
        if (!hasAccess(memberId, fundingId)) {
            repository.save(new FundingAccessJpaEntity(memberId, fundingId));
        }
    }

    @Override
    public void deleteAllOfMember(String memberId) {
        repository.deleteByMemberId(memberId);
    }
}
