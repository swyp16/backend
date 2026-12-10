package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * 참여한 펀딩 카드(B03-P). D-day와 달성률은 화면이 계산한다.
 *
 * @param id 펀딩 ID. 펀딩 상세(E01)로 간다
 * @param imageUrl 대표 상품 사진 주소. 없으면 null
 * @param endDate 마감일(KST 날짜). 이날이 지나면 마감이다
 * @param goalAmount 목표 금액(원)
 * @param confirmedAmount 펀딩 전체의 확인 완료된 금액 합(원). 달성률 계산용
 * @param myAmount 내 참여 금액(원). 메시지만 남겼으면 null
 */
public record ParticipatedFundingResponse(
        String id,
        String title,
        String imageUrl,
        FundingCardStatus status,
        LocalDate endDate,
        long goalAmount,
        long confirmedAmount,
        Long myAmount,
        DepositStatus depositStatus) {

    @Schema(enumAsRef = true,
            description = "PENDING: 확인 대기, CONFIRMED: 확인 완료, UNPAID: 미입금, MESSAGE_ONLY: 금액 없이 메시지만 남김")
    public enum DepositStatus {
        PENDING,
        CONFIRMED,
        UNPAID,
        MESSAGE_ONLY
    }
}
