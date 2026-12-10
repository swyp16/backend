package kr.moadream.wish.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.wish.application.port.inbound.WishItemView;

/**
 * 위시리스트 상품.
 *
 * @param price 가격(원)
 * @param storeName 매장 이름. 없으면 null
 * @param url 상품 링크. 없으면 null
 * @param imageKey 상품 사진 key. 수정할 때 그대로 보낸다. 없으면 null
 * @param imageUrl imageKey 의 주소. 화면 표시용. 사진이 없으면 null
 * @param createdAt 담은 시각
 */
public record WishItemResponse(
        String id,
        String name,
        long price,
        String storeName,
        String url,
        String imageKey,
        String imageUrl,
        Instant createdAt) {

    static WishItemResponse from(WishItemView v) {
        return new WishItemResponse(v.id(), v.name(), v.price(), v.storeName(), v.url(), v.imageKey(), v.imageUrl(),
                v.createdAt());
    }
}
