package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingStatus;

/** 입금 상태를 바꾼 뒤의 모금 현황. 화면은 이 값으로 요약을 고친다. */
public record ChangeDepositStatusResponse(
        @Schema(description = "참여 내역 ID") String participationId,
        @Schema(description = "참여자의 프로필 이름. 토스트에 쓴다") String participantName,
        @Schema(description = "바꾼 뒤의 입금 상태. CONFIRMED(확인 완료) 또는 UNPAID(미입금)") DepositStatus depositStatus,
        @Schema(description = "확인 완료된 금액의 합(원). 화면의 모인 금액이다") long confirmedAmount,
        @Schema(description = "달성률(%). confirmedAmount * 100 / goalAmount 를 소수점 아래에서 버린다")
        long achievementRate,
        @Schema(description = "남은 확인 대기 건수") long pendingCount,
        @Schema(description = "남은 확인 대기 금액의 합(원)") long pendingAmount,
        @Schema(description = "바꾼 뒤의 확인 완료 건수. 확인 완료 탭의 건수다") long confirmedCount,
        @Schema(description = "바꾼 뒤의 펀딩 상태. 진행 중인 펀딩이 확인 완료로 목표에 닿으면 "
                + "ACHIEVED, 미입금으로 바꿔 한도가 생기면 PARTICIPATION_CLOSED 에서 IN_PROGRESS 로 돌아갈 수 있다. "
                + "실패·취소로 끝난 펀딩이 목표에 닿을 때의 상태는 미확정이고, mock 은 끝난 상태를 그대로 준다") FundingStatus fundingStatus) {
}
