package kr.moadream.wish.application.port.in;

import java.util.List;

/**
 * 내 위시리스트 담기·수정·삭제·조회. 다른 회원의 상품이나 없는 상품은 {@link WishItemNotFoundException}이다.
 */
public interface WishlistUseCase {

    /** 최근에 담은 상품이 먼저다. */
    List<WishItemView> list(String memberId);

    WishItemView add(String memberId, WishItemCommand command);

    WishItemView change(String memberId, String itemId, WishItemCommand command);

    void remove(String memberId, String itemId);
}
