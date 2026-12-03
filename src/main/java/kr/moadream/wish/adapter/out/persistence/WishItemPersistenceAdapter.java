package kr.moadream.wish.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import kr.moadream.wish.application.port.out.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.springframework.stereotype.Component;

@Component
class WishItemPersistenceAdapter implements WishItemPort {

    private final WishItemJpaRepository items;

    WishItemPersistenceAdapter(WishItemJpaRepository items) {
        this.items = items;
    }

    @Override
    public List<WishItem> findAllByMemberId(String memberId) {
        return items.findAllByMemberIdOrderByCreatedAtDescIdDesc(memberId).stream()
                .map(WishItemJpaEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<WishItem> findById(String id) {
        return items.findById(id).map(WishItemJpaEntity::toDomain);
    }

    @Override
    public WishItem save(WishItem item) {
        if (item.id() == null) {
            return items.save(WishItemJpaEntity.from(item)).toDomain();
        }
        WishItemJpaEntity entity = items.findById(item.id())
                .orElseThrow(() -> new IllegalStateException("없는 위시리스트 상품이다: " + item.id()));
        entity.change(item);
        return items.saveAndFlush(entity).toDomain();
    }

    @Override
    public void deleteById(String id) {
        items.deleteById(id);
        items.flush();
    }
}
