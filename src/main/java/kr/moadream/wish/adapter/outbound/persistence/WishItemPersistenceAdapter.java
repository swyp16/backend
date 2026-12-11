package kr.moadream.wish.adapter.outbound.persistence;

import static kr.moadream.jooq.Tables.WISH_ITEMS;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.Root;
import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.wish.application.port.outbound.WishItemPort;
import kr.moadream.wish.domain.WishItem;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

@Component
class WishItemPersistenceAdapter implements WishItemPort {

    private final WishItemJpaRepository items;
    private final EntityManager entityManager;
    private final DSLContext sql;

    WishItemPersistenceAdapter(WishItemJpaRepository items, EntityManager entityManager, DSLContext sql) {
        this.items = items;
        this.entityManager = entityManager;
        this.sql = sql;
    }

    @Override
    public List<WishItem> findPageByMemberId(String memberId, PageQuery query) {
        return sql.selectFrom(WISH_ITEMS)
                .where(WISH_ITEMS.MEMBER_ID.eq(memberId))
                .orderBy(WISH_ITEMS.CREATED_AT.desc(), WISH_ITEMS.ID.desc())
                .limit(query.size())
                .offset(query.offset())
                .fetch(r -> new WishItem(r.getId(), r.getMemberId(), r.getName(), r.getPrice(), r.getStoreName(),
                        r.getUrl(), r.getImageKey(), r.getCreatedAt().toInstant()));
    }

    @Override
    public long countByMemberId(String memberId) {
        return items.countByMemberId(memberId);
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

    @Override
    public void deleteAllOfMember(String memberId) {
        // 상품 수만큼 바인드 파라미터를 쓰지 않게 member_id 조건 한 문장으로 지운다.
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaDelete<WishItemJpaEntity> delete = builder.createCriteriaDelete(WishItemJpaEntity.class);
        Root<WishItemJpaEntity> item = delete.from(WishItemJpaEntity.class);
        entityManager.createQuery(delete.where(builder.equal(item.get("memberId"), memberId))).executeUpdate();
    }
}
