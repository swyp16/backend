package kr.moadream.auth.application.port.outbound;

import java.time.Instant;
import java.util.Optional;
import kr.moadream.auth.domain.RefreshToken;

public interface RefreshTokenPort {

    Optional<RefreshToken> findByHash(String tokenHash);

    Optional<Owner> findOwnerByHash(String tokenHash);

    void save(RefreshToken token);

    void deleteFamily(String familyId);

    void deleteExpired(String memberId, Instant now);

    void deleteAllOfMember(String memberId);

    record Owner(String memberId, String familyId) {
    }
}
