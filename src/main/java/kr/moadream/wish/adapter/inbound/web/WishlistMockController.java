package kr.moadream.wish.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.wish.domain.WishItem;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * 고정된 상품 네 개를 주고, 담기·수정은 보낸 값을 그대로 돌려준다. 저장하지 않는다.
 * 수정은 매장 이름을 바꾸지 않는다(예시 상품이면 그 매장 이름, 아니면 null).
 */
@RestController
@Profile("mock")
class WishlistMockController implements WishlistApi {

    private static final Instant ADDED_AT = Instant.parse("2026-12-01T03:00:00Z");

    private static final List<WishItemResponse> ITEMS = List.of(
            new WishItemResponse("Mock0Wish002", "노이즈캔슬링 무선 헤드폰", 389_000L, "사운드랩",
                    "https://smartstore.naver.com/soundlab/products/1", null, null,
                    Instant.parse("2026-12-02T03:00:00Z")),
            new WishItemResponse("Mock0Wish004", "핸드드립 커피 입문 세트", 68_000L, null, null, null, null,
                    Instant.parse("2026-11-30T03:00:00Z")),
            new WishItemResponse("Mock0Wish005", "워싱 리넨 침구 세트", 149_000L, null, null, null, null,
                    Instant.parse("2026-11-29T03:00:00Z")),
            new WishItemResponse("Mock0Wish001", "캐시미어 머플러", 89_000L, "무신사",
                    "https://www.musinsa.com/products/1", null, null, Instant.parse("2026-11-28T03:00:00Z")));

    @Override
    public PageResponse<WishItemResponse> list(String memberId, PageQuery query) {
        return PageResponse.of(ITEMS.stream().skip(query.offset()).limit(query.size()).toList(), query, ITEMS.size());
    }

    @Override
    public WishItemResponse add(String memberId, WishItemRequest request) {
        return echo("Mock0Wish003", request.storeName(), request);
    }

    @Override
    public WishItemResponse change(String memberId, String itemId, WishItemRequest request) {
        String storeName = ITEMS.stream().filter(item -> item.id().equals(itemId)).findFirst()
                .map(WishItemResponse::storeName).orElse(null);
        return echo(itemId, storeName, request);
    }

    @Override
    public void remove(String memberId, String itemId) {
    }

    private static WishItemResponse echo(String id, String storeName, WishItemRequest request) {
        WishItem item = WishItem.add("Mock0Member1", request.name(), request.price(), storeName,
                request.url(), request.imageKey());
        String imageUrl = item.imageKey() == null ? null : "https://example.com/images/" + item.imageKey();
        return new WishItemResponse(id, item.name(), item.price(), item.storeName(), item.url(), item.imageKey(),
                imageUrl, ADDED_AT);
    }
}
