package kr.moadream.wish.application.port.inbound;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;

/**
 * 내 위시리스트 담기·수정·삭제·조회. 다른 회원의 상품이나 없는 상품은 {@link kr.moadream.common.NotFoundException}이다.
 * 탈퇴한 회원은 담거나 고치거나 지울 수 없다(404 MEMBER_NOT_FOUND).
 */
public interface WishlistUseCase {

    /** 한 페이지. 최근에 담은 상품이 먼저다(created_at 내림차순, id 내림차순). */
    PageResponse<WishItemView> list(String memberId, PageQuery query);

    WishItemView add(String memberId, WishItemCommand command);

    WishItemView change(String memberId, String itemId, WishItemCommand command);

    void remove(String memberId, String itemId);
}
