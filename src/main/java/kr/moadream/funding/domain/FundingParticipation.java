package kr.moadream.funding.domain;

import java.util.Objects;

/** 금액 없이 메시지만 남긴 경우 amount는 0원이다. */
public record FundingParticipation(String participantId, long amount, DepositStatus depositStatus) {

    public FundingParticipation {
        Objects.requireNonNull(participantId);
        Objects.requireNonNull(depositStatus);
        if (amount < 0) {
            throw new IllegalArgumentException("Participation amount must be non-negative");
        }
    }

    public boolean countsAsParticipant() {
        return depositStatus == DepositStatus.PENDING || depositStatus == DepositStatus.CONFIRMED;
    }

    public enum DepositStatus {
        PENDING,
        CONFIRMED,
        UNPAID,
        MESSAGE_ONLY
    }
}
