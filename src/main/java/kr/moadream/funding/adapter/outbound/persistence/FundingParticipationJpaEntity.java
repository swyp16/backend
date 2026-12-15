package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort.Notice;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort.OwnParticipation;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;

@Entity
@Table(name = "funding_participations")
class FundingParticipationJpaEntity extends BaseEntity {

    private String fundingId;
    private String memberId;
    private long notifiedAmount;
    private Instant notifiedAt;
    @Enumerated(EnumType.STRING)
    private DepositStatus depositStatus;
    private String message;

    protected FundingParticipationJpaEntity() {
    }

    FundingParticipationJpaEntity(String fundingId, String memberId) {
        this.fundingId = fundingId;
        this.memberId = memberId;
    }

    void notifyTransfer(long amount, String newMessage, Instant now) {
        notifiedAmount = amount;
        notifiedAt = now;
        depositStatus = DepositStatus.PENDING;
        if (message == null && newMessage != null && !newMessage.isBlank()) {
            message = newMessage;
        }
    }

    OwnParticipation ownParticipation() {
        return new OwnParticipation(notice(), getCreatedAt(), message);
    }

    Notice notice() {
        return new Notice(getId(), notifiedAmount, notifiedAt, depositStatus, message != null);
    }
}
