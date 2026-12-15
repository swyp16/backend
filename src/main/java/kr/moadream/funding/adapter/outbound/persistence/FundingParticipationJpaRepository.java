package kr.moadream.funding.adapter.outbound.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface FundingParticipationJpaRepository extends JpaRepository<FundingParticipationJpaEntity, String> {

    Optional<FundingParticipationJpaEntity> findByFundingIdAndMemberId(String fundingId, String memberId);
}
