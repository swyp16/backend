package kr.moadream.funding.adapter.outbound.persistence;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface AccountHolderLookupJpaRepository extends JpaRepository<AccountHolderLookupJpaEntity, String> {

    long countByMemberIdAndCreatedAtGreaterThanEqual(String memberId, Instant since);

    Optional<AccountHolderLookupJpaEntity> findByIdAndMemberId(String id, String memberId);
}
