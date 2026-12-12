package kr.moadream.support.adapter.outbound.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface InquiryJpaRepository extends JpaRepository<InquiryJpaEntity, String> {

    long countByMemberId(String memberId);

    Optional<InquiryJpaEntity> findByIdAndMemberId(String id, String memberId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InquiryJpaEntity> findLockedByIdAndMemberId(String id, String memberId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InquiryJpaEntity> findLockedById(String id);
}
