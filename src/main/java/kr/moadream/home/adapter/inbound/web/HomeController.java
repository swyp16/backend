package kr.moadream.home.adapter.inbound.web;

import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 실제 서버의 fundings 는 빈 배열이다. */
@RestController
@Profile("!mock")
class HomeController implements HomeApi {

    private static final int WISH_ITEM_LIMIT = 3;

    private final WishlistUseCase wishlist;

    HomeController(WishlistUseCase wishlist) {
        this.wishlist = wishlist;
    }

    @Override
    public HomeResponse summary(String memberId) {
        List<HomeWishItemResponse> wishItems = wishlist.list(memberId, new PageQuery(0, WISH_ITEM_LIMIT)).items()
                .stream()
                .map(HomeWishItemResponse::from)
                .toList();
        return new HomeResponse(List.of(), wishItems);
    }
}
