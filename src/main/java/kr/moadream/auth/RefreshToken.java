package kr.moadream.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import kr.moadream.common.persistence.BaseEntity;

@Entity
@Table(name = "refresh_tokens")
class RefreshToken extends BaseEntity {

    @Column(nullable = false, length = 12)
    private String memberId;

    @Column(nullable = false, length = 12)
    private String familyId;

    @Column(nullable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant rotatedAt;

    protected RefreshToken() {
    }

    RefreshToken(String memberId, String familyId, String tokenHash, Instant expiresAt) {
        this.memberId = memberId;
        this.familyId = familyId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    String getMemberId() {
        return memberId;
    }

    String getFamilyId() {
        return familyId;
    }

    boolean isUsableAt(Instant now, Duration grace) {
        return now.isBefore(expiresAt) && (rotatedAt == null || now.isBefore(rotatedAt.plus(grace)));
    }

    void rotate(Instant now) {
        if (rotatedAt == null) {
            rotatedAt = now;
        }
    }
}
