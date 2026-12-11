package kr.moadream.wish.application.port.outbound;

import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.wish.domain.WishItem;

public interface WishItemPort {

    /** 한 페이지. 담은 시각이 늦은 것부터, 시각이 같으면 ID 역순이다. */
    List<WishItem> findPageByMemberId(String memberId, PageQuery query);

    long countByMemberId(String memberId);

    Optional<WishItem> findById(String id);

    /** ID가 없으면 새로 저장하고, 있으면 그 행을 고친다. ID와 담은 시각이 채워진 상품을 돌려준다. */
    WishItem save(WishItem item);

    void deleteById(String id);

    void deleteAllOfMember(String memberId);
}
