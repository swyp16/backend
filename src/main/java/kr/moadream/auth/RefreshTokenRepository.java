package kr.moadream.auth;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByFamilyId(String familyId);

    List<RefreshToken> findByMemberIdAndExpiresAtBefore(String memberId, Instant time);

    List<RefreshToken> findByMemberIdAndRotatedAtBefore(String memberId, Instant time);
}
