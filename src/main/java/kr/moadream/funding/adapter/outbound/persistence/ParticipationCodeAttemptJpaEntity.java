package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.funding.domain.ParticipationCodeAttempt;

@Entity
@Table(name = "participation_code_attempts")
class ParticipationCodeAttemptJpaEntity extends BaseEntity {

    @Column(name = "member_id")
    private String memberId;

    @Column(name = "failure_count")
    private int failureCount;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    protected ParticipationCodeAttemptJpaEntity() {
    }

    ParticipationCodeAttemptJpaEntity(String memberId) {
        this.memberId = memberId;
    }

    ParticipationCodeAttempt toDomain() {
        return new ParticipationCodeAttempt(failureCount, lockedUntil);
    }

    void update(ParticipationCodeAttempt attempt) {
        this.failureCount = attempt.failureCount();
        this.lockedUntil = attempt.lockedUntil();
    }
}
