package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;

/**
 * 받은 선물 카드(B03-G).
 *
 * @param id 펀딩 ID. 선물 공개(F03)로 간다
 * @param arrivedAt 도착 시각. 화면은 KST 날짜로 보여 준다
 * @param productName 첫 번째 상품 이름
 * @param imageUrl 첫 번째 상품 사진 주소. 없으면 null
 * @param productCount 상품 수
 * @param friendCount 친구 수
 */
public record ReceivedGiftResponse(
        String id,
        Instant arrivedAt,
        String productName,
        String imageUrl,
        int productCount,
        int friendCount) {
}
