package kr.moadream.auth.adapter.outbound.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, String> {

    Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

    Optional<OwnerView> findOwnerByTokenHash(String tokenHash);

    interface OwnerView {

        String getMemberId();

        String getFamilyId();
    }
}
