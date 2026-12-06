package kr.moadream.auth.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.auth.domain.RefreshToken;
import kr.moadream.common.persistence.BaseEntity;

@Entity
@Table(name = "refresh_tokens")
class RefreshTokenJpaEntity extends BaseEntity {

    @Column(nullable = false, length = 12)
    private String memberId;

    @Column(nullable = false, length = 12)
    private String familyId;

    @Column(nullable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant rotatedAt;

    protected RefreshTokenJpaEntity() {
    }

    static RefreshTokenJpaEntity from(RefreshToken token) {
        RefreshTokenJpaEntity entity = new RefreshTokenJpaEntity();
        entity.memberId = token.memberId();
        entity.familyId = token.familyId();
        entity.tokenHash = token.tokenHash();
        entity.expiresAt = token.expiresAt();
        entity.rotatedAt = token.rotatedAt();
        return entity;
    }

    RefreshToken toDomain() {
        return RefreshToken.restore(getId(), memberId, familyId, tokenHash, expiresAt, rotatedAt);
    }

    void rotatedAt(Instant rotatedAt) {
        this.rotatedAt = rotatedAt;
    }
}
