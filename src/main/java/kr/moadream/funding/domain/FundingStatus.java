package kr.moadream.funding.domain;

public enum FundingStatus {
    IN_PROGRESS,
    PARTICIPATION_CLOSED,
    ACHIEVED,
    FAILED,
    CANCELED;

    public boolean isFinal() {
        return this == ACHIEVED || this == FAILED || this == CANCELED;
    }
}
