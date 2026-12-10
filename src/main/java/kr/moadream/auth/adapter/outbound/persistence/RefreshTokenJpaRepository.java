package kr.moadream.auth.adapter.outbound.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, String> {

    Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

    Optional<OwnerView> findOwnerByTokenHash(String tokenHash);

    List<RefreshTokenJpaEntity> findByFamilyId(String familyId);

    List<RefreshTokenJpaEntity> findByMemberIdAndExpiresAtBefore(String memberId, Instant time);

    List<RefreshTokenJpaEntity> findByMemberId(String memberId);

    interface OwnerView {

        String getMemberId();

        String getFamilyId();
    }
}
