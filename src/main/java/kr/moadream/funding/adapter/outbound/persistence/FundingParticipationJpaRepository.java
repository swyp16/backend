package kr.moadream.funding.adapter.outbound.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface FundingParticipationJpaRepository extends JpaRepository<FundingParticipationJpaEntity, String> {

    List<FundingParticipationJpaEntity> findAllByFundingId(String fundingId);

    Optional<FundingParticipationJpaEntity> findByFundingIdAndMemberId(String fundingId, String memberId);
}
