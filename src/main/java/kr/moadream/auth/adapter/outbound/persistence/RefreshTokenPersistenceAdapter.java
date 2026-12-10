package kr.moadream.auth.adapter.outbound.persistence;

import java.time.Instant;
import java.util.Optional;
import kr.moadream.auth.application.port.outbound.RefreshTokenPort;
import kr.moadream.auth.domain.RefreshToken;
import org.springframework.stereotype.Component;

@Component
class RefreshTokenPersistenceAdapter implements RefreshTokenPort {

    private final RefreshTokenJpaRepository tokens;

    RefreshTokenPersistenceAdapter(RefreshTokenJpaRepository tokens) {
        this.tokens = tokens;
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return tokens.findByTokenHash(tokenHash).map(RefreshTokenJpaEntity::toDomain);
    }

    @Override
    public Optional<Owner> findOwnerByHash(String tokenHash) {
        return tokens.findOwnerByTokenHash(tokenHash).map(view -> new Owner(view.getMemberId(), view.getFamilyId()));
    }

    @Override
    public void save(RefreshToken token) {
        if (token.id() == null) {
            tokens.save(RefreshTokenJpaEntity.from(token));
            return;
        }
        tokens.findById(token.id()).ifPresent(entity -> entity.rotatedAt(token.rotatedAt()));
    }

    @Override
    public void deleteFamily(String familyId) {
        tokens.deleteAllInBatch(tokens.findByFamilyId(familyId));
    }

    @Override
    public void deleteExpired(String memberId, Instant now) {
        tokens.deleteAllInBatch(tokens.findByMemberIdAndExpiresAtBefore(memberId, now));
    }

    @Override
    public void deleteAllOfMember(String memberId) {
        tokens.deleteAllInBatch(tokens.findByMemberId(memberId));
    }
}
