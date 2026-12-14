package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import kr.moadream.common.Policy;
import kr.moadream.funding.domain.FundingStatus;

/** 모금 현황 요약(D01). */
public record FundingCollectionResponse(
        @Schema(description = "펀딩 ID") String fundingId,
        @Schema(description = "펀딩 이름. 내 활동 목록(B03) 카드의 title 과 같다") String title,
        @Schema(description = "펀딩 상태. IN_PROGRESS(진행 중), PARTICIPATION_CLOSED(참여 마감), ACHIEVED(달성), "
                + "FAILED(실패), CANCELED(취소)") FundingStatus status,
        @Schema(description = "마감일(KST 날짜). 화면에는 이날 23:59, 실제 마감은 다음 날 00:00 KST다") LocalDate endDate,
        @Schema(description = "마감일까지 남은 날 수(KST). 마감일 당일이 0(D-day)이다. 끝난 펀딩(달성·실패·취소)은 null",
                nullable = true) Integer remainingDays,
        @Schema(description = "목표 금액(원)") long goalAmount,
        @Schema(description = "확인 완료된 금액의 합(원). 화면의 모인 금액이다") long confirmedAmount,
        @Schema(description = "달성률(%). confirmedAmount * 100 / goalAmount 를 소수점 아래에서 버린다")
        long achievementRate,
        @Schema(description = "목표까지 남은 금액(원). 목표를 채웠으면 0") long shortfallAmount,
        @Schema(description = "확인 대기 건수. 확인 대기 탭의 건수이자 배너(D01-3)의 건수다") long pendingCount,
        @Schema(description = "확인 대기 금액의 합(원)") long pendingAmount,
        @Schema(description = "확인 완료 건수. 확인 완료 탭의 건수이자, 끝난 펀딩에서는 돌려줄 사람 수(D01-F)다. "
                + "금액의 합은 confirmedAmount 다") long confirmedCount,
        @Schema(description = "전체 탭의 건수. 메시지만 남긴 건도 센다") long totalCount,
        @Schema(description = "남은 기간 연장 횟수. 화면의 연장 횟수 표시에 쓴다. 연장 버튼을 보여 줄지는 extendable 로 정한다")
        int remainingExtensionCount,
        @Schema(description = "지금 기간을 연장할 수 있는지. 진행 중이고, 연장 횟수가 남았고, 한 번 연장한 마감일이 "
                + "개설일부터 최대 기간(Policy.FUNDING_MAX_PERIOD) 안일 때 true. false 면 연장 버튼을 숨긴다")
        boolean extendable,
        @Schema(description = "마감 임박 배너(D01-10)를 보여 줄지. 진행 중이고, 남은 기간이 "
                + Policy.FUNDING_DEADLINE_SOON_DAYS + "일 이하이고, "
                + "목표에 못 미쳤고, 연장할 수 있을 때(extendable) true") boolean deadlineBannerVisible,
        @Schema(description = "공유 링크 경로. 개설 응답(C04)의 shareLink 와 같다") String shareLink,
        @Schema(description = "참여코드. 개설 응답(C04)의 participationCode 와 같다") String participationCode) {
}
