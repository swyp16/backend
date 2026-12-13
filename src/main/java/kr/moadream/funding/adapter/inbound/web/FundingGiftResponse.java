package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record FundingGiftResponse(
        @Schema(description = "REVEALED 선물 공개(F03). 목표를 이루기 전이면 NOT_READY 로 '준비 중' 안내(F-2)를 보여 준다")
        GiftResult result,
        @Schema(description = "받는 사람 이름. NOT_READY 면 null", example = "이서연")
        String recipientName,
        @Schema(description = "친구 수. 송금이 확인 완료된 사람만 센다. 메시지만 남긴 사람은 세지 않는다. "
                + "참여 기능이 들어오기 전까지 실제 서버는 0이다. NOT_READY 면 0", example = "10")
        int friendCount,
        @Schema(description = "대표 상품(첫 번째 상품). NOT_READY 면 null")
        GiftItem mainItem,
        @Schema(description = "대표 상품을 뺀 나머지 상품 이름(등록 순서). 화면은 '○○까지 함께', '외 N개'로 쓴다. "
                + "없으면 빈 배열이다. NOT_READY 면 빈 배열")
        List<String> otherItemNames,
        @Schema(description = "개설자 이름. NOT_READY 면 null", example = "김유나")
        String ownerName) {

    public enum GiftResult {
        REVEALED,
        NOT_READY
    }

    /**
     * 대표 상품(F03-1).
     *
     * @param name 상품 이름
     * @param storeName 쇼핑몰 이름. 없으면 null
     * @param imageUrl 상품 사진 주소. 없으면 null
     */
    public record GiftItem(String name, String storeName, String imageUrl) {
    }
}
