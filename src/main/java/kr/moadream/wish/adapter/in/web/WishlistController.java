package kr.moadream.wish.adapter.in.web;

import kr.moadream.wish.application.port.in.WishlistUseCase;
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
    public WishlistResponse list(String memberId) {
        return WishlistResponse.from(wishlist.list(memberId));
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
