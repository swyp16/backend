package kr.moadream.wish.application.service;

import kr.moadream.member.application.port.inbound.MemberWithdrawnEvent;
import kr.moadream.wish.application.port.outbound.WishItemPort;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 탈퇴한 회원의 위시리스트 상품을 모두 지운다. 탈퇴와 같은 트랜잭션에서 돈다. */
@Component
class WishlistWithdrawalListener {

    private final WishItemPort wishItems;

    WishlistWithdrawalListener(WishItemPort wishItems) {
        this.wishItems = wishItems;
    }

    @EventListener
    void deleteWishItems(MemberWithdrawnEvent event) {
        wishItems.deleteAllOfMember(event.memberId());
    }
}
