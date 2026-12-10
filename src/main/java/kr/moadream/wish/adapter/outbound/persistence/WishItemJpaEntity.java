package kr.moadream.wish.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.wish.domain.WishItem;

@Entity
@Table(name = "wish_items")
class WishItemJpaEntity extends BaseEntity {

    @Column(nullable = false, length = 12)
    private String memberId;

    @Column(nullable = false, length = WishItem.NAME_MAX_LENGTH)
    private String name;

    @Column(nullable = false)
    private long price;

    @Column(length = WishItem.STORE_NAME_MAX_LENGTH)
    private String storeName;

    @Column(length = WishItem.URL_MAX_LENGTH)
    private String url;

    @Column(length = WishItem.IMAGE_KEY_MAX_LENGTH)
    private String imageKey;

    protected WishItemJpaEntity() {
    }

    static WishItemJpaEntity from(WishItem item) {
        WishItemJpaEntity entity = new WishItemJpaEntity();
        entity.memberId = item.memberId();
        entity.change(item);
        return entity;
    }

    /** 회원은 그대로 두고 상품 내용을 바꾼다. */
    void change(WishItem item) {
        name = item.name();
        price = item.price();
        storeName = item.storeName();
        url = item.url();
        imageKey = item.imageKey();
    }

    WishItem toDomain() {
        return new WishItem(getId(), memberId, name, price, storeName, url, imageKey, getCreatedAt());
    }
}
