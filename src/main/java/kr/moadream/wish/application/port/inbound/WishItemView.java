package kr.moadream.wish.application.port.inbound;

import java.time.Instant;

/**
 * 위시리스트 상품.
 *
 * @param price 가격(원)
 * @param imageUrl imageKey 의 주소. 사진이 없으면 null
 * @param createdAt 담은 시각
 */
public record WishItemView(
        String id,
        String name,
        long price,
        String storeName,
        String url,
        String imageKey,
        String imageUrl,
        Instant createdAt) {
}
