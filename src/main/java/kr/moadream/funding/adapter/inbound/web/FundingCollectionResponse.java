package kr.moadream.funding.adapter.inbound.web;

import java.time.LocalDate;
import kr.moadream.funding.domain.FundingStatus;

/**
 * 모금 현황 요약(D01).
 *
 * @param title                   펀딩 이름. 내 활동 목록(B03) 카드의 title 과 같다
 * @param endDate                 마감일(KST 날짜). 화면에는 이날 23:59, 실제 마감은 다음 날 00:00 KST다
 * @param remainingDays           마감일까지 남은 날 수(KST). 마감일 당일이 0(D-day)이다. 끝난 펀딩(달성·실패·취소)은 null
 * @param confirmedAmount         확인 완료된 금액의 합(원). 화면의 모인 금액이다
 * @param achievementRate         달성률(%). confirmedAmount * 100 / goalAmount 를 소수점 아래에서 버린다
 * @param shortfallAmount         목표까지 남은 금액(원). 목표를 채웠으면 0
 * @param pendingCount            확인 대기 건수. 확인 대기 탭의 건수이자 배너(D01-3)의 건수다
 * @param pendingAmount           확인 대기 금액의 합(원)
 * @param totalCount              전체 탭의 건수. 메시지만 남긴 건도 센다
 * @param remainingExtensionCount 남은 기간 연장 횟수
 * @param deadlineBannerVisible   마감 임박 배너(D01-10)를 보여 줄지. 진행 중이고, 남은 기간이 3일 이하이고,
 *                                목표에 못 미쳤고, 연장 횟수가 남았을 때 true
 * @param shareLink               공유 링크 경로. 개설 응답(C04)의 shareLink 와 같다
 * @param participationCode       참여코드. 개설 응답(C04)의 participationCode 와 같다
 */
public record FundingCollectionResponse(
        String fundingId,
        String title,
        FundingStatus status,
        LocalDate endDate,
        Integer remainingDays,
        long goalAmount,
        long confirmedAmount,
        long achievementRate,
        long shortfallAmount,
        long pendingCount,
        long pendingAmount,
        long totalCount,
        int remainingExtensionCount,
        boolean deadlineBannerVisible,
        String shareLink,
        String participationCode) {
}
