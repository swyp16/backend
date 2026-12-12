package kr.moadream.wish.application.service;

import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.image.application.port.inbound.GetImageUrlQuery;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.wish.application.port.inbound.ConsumeWishItemsUseCase;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.application.port.inbound.WishItemView;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import kr.moadream.wish.application.port.outbound.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class WishlistService implements WishlistUseCase, ConsumeWishItemsUseCase {

    private final WishItemPort wishItems;
    private final GetImageUrlQuery getImageUrl;
    private final LockMemberUseCase lockMember;

    WishlistService(WishItemPort wishItems, GetImageUrlQuery getImageUrl, LockMemberUseCase lockMember) {
        this.wishItems = wishItems;
        this.getImageUrl = getImageUrl;
        this.lockMember = lockMember;
    }

    @Override
    public PageResponse<WishItemView> list(String memberId, PageQuery query) {
        return PageResponse.of(wishItems.findPageByMemberId(memberId, query).stream().map(this::view).toList(), query,
                wishItems.countByMemberId(memberId));
    }

    @Override
    @Transactional
    public WishItemView add(String memberId, WishItemCommand command) {
        lockActiveMember(memberId);
        return view(save(WishItem.add(memberId, command.name(), command.price(), command.storeName(),
                command.url(), command.imageKey())));
    }

    @Override
    @Transactional
    public WishItemView change(String memberId, String itemId, WishItemCommand command) {
        lockActiveMember(memberId);
        WishItem item = findOwned(memberId, itemId);
        try {
            return view(save(item.change(command.name(), command.price(), command.url(), command.imageKey())));
        } catch (OptimisticLockingFailureException e) {
            throw new NotFoundException(); // 읽은 뒤 다른 요청이 지웠다
        }
    }

    @Override
    @Transactional
    public void remove(String memberId, String itemId) {
        lockActiveMember(memberId);
        String id = findOwned(memberId, itemId).id();
        try {
            wishItems.deleteById(id);
        } catch (OptimisticLockingFailureException e) {
            throw new NotFoundException(); // 읽은 뒤 다른 요청이 지웠다
        }
    }

    @Override
    @Transactional
    public List<WishItemCommand> consume(String memberId, List<String> itemIds) {
        lockActiveMember(memberId);
        List<WishItem> selected = itemIds.stream().map(id -> findOwned(memberId, id)).toList();
        selected.forEach(item -> wishItems.deleteById(item.id()));
        return selected.stream()
                .map(item -> new WishItemCommand(item.name(), item.price(), item.storeName(), item.url(), item.imageKey()))
                .toList();
    }

    /** 탈퇴와 겹쳐 상품이 남지 않게 회원 행을 트랜잭션 끝까지 잠근다. 탈퇴했거나 없는 회원이면 404 MEMBER_NOT_FOUND 다. */
    private void lockActiveMember(String memberId) {
        if (!lockMember.lockActive(memberId)) {
            throw new MemberNotFoundException();
        }
    }

    /** 잘못된 key 가 저장되면 그 회원의 목록 조회가 모두 실패하므로 저장 전에 형식을 본다. */
    private WishItem save(WishItem item) {
        if (item.imageKey() != null && !item.imageKey().matches(GetImageUrlQuery.KEY_REGEX)) {
            throw new IllegalArgumentException("쓸 수 없는 이미지 key: " + item.imageKey());
        }
        return wishItems.save(item);
    }

    private WishItem findOwned(String memberId, String itemId) {
        return wishItems.findById(itemId)
                .filter(item -> item.isOwnedBy(memberId))
                .orElseThrow(NotFoundException::new);
    }

    private WishItemView view(WishItem item) {
        String imageUrl = item.imageKey() == null ? null : getImageUrl.url(item.imageKey());
        return new WishItemView(item.id(), item.name(), item.price(), item.storeName(), item.url(), item.imageKey(),
                imageUrl, item.createdAt());
    }
}
