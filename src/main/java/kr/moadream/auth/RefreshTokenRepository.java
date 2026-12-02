package kr.moadream.auth;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findForUpdateByTokenHash(String tokenHash);

    List<RefreshToken> findByFamilyId(String familyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<RefreshToken> findForUpdateByFamilyId(String familyId);

    List<RefreshToken> findByMemberIdAndExpiresAtBefore(String memberId, Instant time);

    List<RefreshToken> findByMemberIdAndRotatedAtBefore(String memberId, Instant time);
}
