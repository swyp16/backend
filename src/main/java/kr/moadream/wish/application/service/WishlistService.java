package kr.moadream.wish.application.service;

import java.util.List;
import kr.moadream.image.application.port.in.GetImageUrlQuery;
import kr.moadream.wish.application.port.in.WishItemCommand;
import kr.moadream.wish.application.port.in.WishItemNotFoundException;
import kr.moadream.wish.application.port.in.WishItemView;
import kr.moadream.wish.application.port.in.WishlistUseCase;
import kr.moadream.wish.application.port.out.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class WishlistService implements WishlistUseCase {

    private final WishItemPort wishItems;
    private final GetImageUrlQuery getImageUrl;

    WishlistService(WishItemPort wishItems, GetImageUrlQuery getImageUrl) {
        this.wishItems = wishItems;
        this.getImageUrl = getImageUrl;
    }

    @Override
    public List<WishItemView> list(String memberId) {
        return wishItems.findAllByMemberId(memberId).stream().map(this::view).toList();
    }

    @Override
    @Transactional
    public WishItemView add(String memberId, WishItemCommand command) {
        return view(wishItems.save(WishItem.add(memberId, command.name(), command.price(), command.storeName(),
                command.url(), command.imageKey())));
    }

    @Override
    @Transactional
    public WishItemView change(String memberId, String itemId, WishItemCommand command) {
        WishItem item = findOwned(memberId, itemId);
        try {
            return view(wishItems.save(item.change(command.name(), command.price(), command.storeName(),
                    command.url(), command.imageKey())));
        } catch (OptimisticLockingFailureException e) {
            throw new WishItemNotFoundException(); // 읽은 뒤 다른 요청이 지웠다
        }
    }

    @Override
    @Transactional
    public void remove(String memberId, String itemId) {
        String id = findOwned(memberId, itemId).id();
        try {
            wishItems.deleteById(id);
        } catch (OptimisticLockingFailureException e) {
            throw new WishItemNotFoundException(); // 읽은 뒤 다른 요청이 지웠다
        }
    }

    private WishItem findOwned(String memberId, String itemId) {
        return wishItems.findById(itemId)
                .filter(item -> item.isOwnedBy(memberId))
                .orElseThrow(WishItemNotFoundException::new);
    }

    private WishItemView view(WishItem item) {
        String imageUrl = item.imageKey() == null ? null : getImageUrl.url(item.imageKey());
        return new WishItemView(item.id(), item.name(), item.price(), item.storeName(), item.url(), item.imageKey(),
                imageUrl, item.createdAt());
    }
}
