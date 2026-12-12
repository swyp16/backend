package kr.moadream.wish.application.port.inbound;

import java.util.List;

public interface ConsumeWishItemsUseCase {

    /** 선택 순서대로 상품 정보를 돌려주고, 호출자의 트랜잭션에서 위시리스트에서 제거한다. */
    List<WishItemCommand> consume(String memberId, List<String> itemIds);
}
