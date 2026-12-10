package kr.moadream.funding.adapter.inbound.web;

import java.time.LocalDate;

/**
 * 내가 연 펀딩 카드(B03). D-day와 달성률은 화면이 계산한다.
 *
 * @param id 펀딩 ID. 모금 현황(D01)으로 간다
 * @param imageUrl 대표 상품 사진 주소. 없으면 null
 * @param endDate 마감일(KST 날짜). 이날이 지나면 마감이다
 * @param goalAmount 목표 금액(원)
 * @param confirmedAmount 확인 완료된 금액의 합(원). 카드의 모인 금액이다
 */
public record OpenedFundingResponse(
        String id,
        String title,
        String imageUrl,
        FundingCardStatus status,
        LocalDate endDate,
        long goalAmount,
        long confirmedAmount) {
}
