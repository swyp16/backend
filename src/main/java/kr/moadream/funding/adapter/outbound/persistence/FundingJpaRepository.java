package kr.moadream.funding.adapter.outbound.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface FundingJpaRepository extends JpaRepository<FundingJpaEntity, String> {

    Optional<FundingJpaEntity> findByOwnerIdAndLookupId(String ownerId, String lookupId);
}
