package kr.moadream.wish.adapter.in.web;

import java.util.List;
import kr.moadream.wish.application.port.in.WishItemView;

/**
 * 내 위시리스트.
 *
 * @param items 최근에 담은 상품부터
 */
public record WishlistResponse(List<WishItemResponse> items) {

    static WishlistResponse from(List<WishItemView> views) {
        return new WishlistResponse(views.stream().map(WishItemResponse::from).toList());
    }
}
