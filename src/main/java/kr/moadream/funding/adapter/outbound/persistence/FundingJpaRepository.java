package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface FundingJpaRepository extends JpaRepository<FundingJpaEntity, String> {

    Optional<FundingJpaEntity> findByOwnerIdAndLookupId(String ownerId, String lookupId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FundingJpaEntity> findLockedById(String id);
}
