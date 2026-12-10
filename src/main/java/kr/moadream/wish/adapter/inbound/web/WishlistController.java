package kr.moadream.wish.adapter.inbound.web;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.wish.application.port.inbound.WishItemView;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class WishlistController implements WishlistApi {

    private final WishlistUseCase wishlist;

    WishlistController(WishlistUseCase wishlist) {
        this.wishlist = wishlist;
    }

    @Override
    public PageResponse<WishItemResponse> list(String memberId, PageQuery query) {
        PageResponse<WishItemView> page = wishlist.list(memberId, query);
        return new PageResponse<>(page.items().stream().map(WishItemResponse::from).toList(), page.page(),
                page.size(), page.totalCount(), page.hasNext());
    }

    @Override
    public WishItemResponse add(String memberId, WishItemRequest request) {
        return WishItemResponse.from(wishlist.add(memberId, request.toCommand()));
    }

    @Override
    public WishItemResponse change(String memberId, String itemId, WishItemRequest request) {
        return WishItemResponse.from(wishlist.change(memberId, itemId, request.toCommand()));
    }

    @Override
    public void remove(String memberId, String itemId) {
        wishlist.remove(memberId, itemId);
    }
}
