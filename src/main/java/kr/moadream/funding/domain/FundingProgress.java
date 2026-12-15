package kr.moadream.funding.domain;

/**
 * achievementRate는 소수점 아래를 내린 정수 퍼센트로, 초과 달성 시 100보다 클 수 있다.
 * availableAmount는 금액 기준 잔여 한도다. 새 참여와 E02 입력에는 IN_PROGRESS일 때 이 한도를 사용한다.
 */
public record FundingProgress(
        FundingStatus status,
        long confirmedAmount,
        long achievementRate,
        long availableAmount,
        long shortfallAmount,
        int participantCount,
        long pendingAmount) {
}
