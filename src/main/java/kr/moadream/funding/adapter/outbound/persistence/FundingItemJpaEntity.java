package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Item;

@Entity
@Table(name = "funding_items")
class FundingItemJpaEntity extends BaseEntity {

    private String fundingId;
    private int position;
    private String name;
    private long price;
    private String storeName;
    private String url;
    private String imageKey;

    protected FundingItemJpaEntity() {
    }

    FundingItemJpaEntity(String fundingId, int position, Item item) {
        this.fundingId = fundingId;
        this.position = position;
        this.name = item.name();
        this.price = item.price();
        this.storeName = item.storeName();
        this.url = item.url();
        this.imageKey = item.imageKey();
    }
}
