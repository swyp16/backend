package kr.moadream.wish.adapter.in.web;

import java.time.Instant;
import java.util.List;
import kr.moadream.wish.domain.WishItem;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 고정된 상품 두 개를 주고, 담기·수정은 보낸 값을 그대로 돌려준다. 저장하지 않는다. */
@RestController
@Profile("mock")
class WishlistMockController implements WishlistApi {

    private static final Instant ADDED_AT = Instant.parse("2026-12-01T03:00:00Z");

    @Override
    public WishlistResponse list(String memberId) {
        return new WishlistResponse(List.of(
                new WishItemResponse("Mock0Wish002", "노이즈캔슬링 무선 헤드폰", 389_000L, "사운드랩",
                        "https://smartstore.naver.com/soundlab/products/1", null, null,
                        Instant.parse("2026-12-02T03:00:00Z")),
                new WishItemResponse("Mock0Wish001", "캐시미어 머플러", 89_000L, "무신사",
                        "https://www.musinsa.com/products/1", null, null, ADDED_AT)));
    }

    @Override
    public WishItemResponse add(String memberId, WishItemRequest request) {
        return echo("Mock0Wish003", request);
    }

    @Override
    public WishItemResponse change(String memberId, String itemId, WishItemRequest request) {
        return echo(itemId, request);
    }

    @Override
    public void remove(String memberId, String itemId) {
    }

    private static WishItemResponse echo(String id, WishItemRequest request) {
        WishItem item = WishItem.add("Mock0Member1", request.name(), request.price(), request.storeName(),
                request.url(), request.imageKey());
        String imageUrl = item.imageKey() == null ? null : "https://example.com/images/" + item.imageKey();
        return new WishItemResponse(id, item.name(), item.price(), item.storeName(), item.url(), item.imageKey(),
                imageUrl, ADDED_AT);
    }
}
