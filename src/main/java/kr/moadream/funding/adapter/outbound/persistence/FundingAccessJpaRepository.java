package kr.moadream.funding.adapter.outbound.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface FundingAccessJpaRepository extends JpaRepository<FundingAccessJpaEntity, String> {

    boolean existsByMemberIdAndFundingId(String memberId, String fundingId);

    void deleteByMemberId(String memberId);
}
