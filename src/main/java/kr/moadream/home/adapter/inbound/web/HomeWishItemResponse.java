package kr.moadream.home.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.moadream.wish.application.port.inbound.WishItemView;

/**
 * 홈의 위시리스트 상품 타일.
 *
 * @param price 가격(원)
 * @param imageUrl 상품 사진 주소. 없으면 null
 */
public record HomeWishItemResponse(
        String id,
        String name,
        long price,
        @Schema(description = "상품 사진 주소. 없으면 null", nullable = true) String imageUrl) {

    static HomeWishItemResponse from(WishItemView v) {
        return new HomeWishItemResponse(v.id(), v.name(), v.price(), v.imageUrl());
    }
}
