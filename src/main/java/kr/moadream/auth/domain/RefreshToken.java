package kr.moadream.auth.domain;

import java.time.Duration;
import java.time.Instant;

public class RefreshToken {

    private final String id;
    private final String memberId;
    private final String familyId;
    private final String tokenHash;
    private final Instant expiresAt;
    private Instant rotatedAt;

    private RefreshToken(String id, String memberId, String familyId, String tokenHash, Instant expiresAt,
            Instant rotatedAt) {
        this.id = id;
        this.memberId = memberId;
        this.familyId = familyId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.rotatedAt = rotatedAt;
    }

    /** 새로 발급한다. ID는 저장할 때 정해진다. */
    public static RefreshToken issue(String memberId, String familyId, String tokenHash, Instant expiresAt) {
        return new RefreshToken(null, memberId, familyId, tokenHash, expiresAt, null);
    }

    public static RefreshToken restore(String id, String memberId, String familyId, String tokenHash,
            Instant expiresAt, Instant rotatedAt) {
        return new RefreshToken(id, memberId, familyId, tokenHash, expiresAt, rotatedAt);
    }

    public boolean isUsableAt(Instant now, Duration grace) {
        return now.isBefore(expiresAt) && (rotatedAt == null || now.isBefore(rotatedAt.plus(grace)));
    }

    public void rotate(Instant now) {
        if (rotatedAt == null) {
            rotatedAt = now;
        }
    }

    public String id() {
        return id;
    }

    public String memberId() {
        return memberId;
    }

    public String familyId() {
        return familyId;
    }

    public String tokenHash() {
        return tokenHash;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public Instant rotatedAt() {
        return rotatedAt;
    }
}
