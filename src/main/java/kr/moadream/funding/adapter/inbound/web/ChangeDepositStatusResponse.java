package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingStatus;

/**
 * 입금 상태를 바꾼 뒤의 모금 현황. 화면은 이 값으로 요약을 고친다.
 *
 * @param participantName 참여자의 프로필 이름. 토스트에 쓴다
 * @param depositStatus   바꾼 뒤의 입금 상태
 * @param confirmedAmount 확인 완료된 금액의 합(원). 화면의 모인 금액이다
 * @param achievementRate 달성률(%). confirmedAmount / goalAmount 를 소수점 아래에서 버린다
 * @param pendingCount    남은 확인 대기 건수
 * @param pendingAmount   남은 확인 대기 금액의 합(원)
 * @param fundingStatus   바꾼 뒤의 펀딩 상태. 확인 완료로 목표에 닿으면 ACHIEVED,
 *                        미입금으로 바꿔 한도가 생기면 PARTICIPATION_CLOSED 에서 IN_PROGRESS 로 돌아갈 수 있다
 */
public record ChangeDepositStatusResponse(
        String participationId,
        String participantName,
        DepositStatus depositStatus,
        long confirmedAmount,
        long achievementRate,
        long pendingCount,
        long pendingAmount,
        FundingStatus fundingStatus) {
}
