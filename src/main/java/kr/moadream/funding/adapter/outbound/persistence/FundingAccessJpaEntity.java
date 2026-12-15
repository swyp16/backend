package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kr.moadream.common.persistence.BaseEntity;

@Entity
@Table(name = "funding_accesses")
class FundingAccessJpaEntity extends BaseEntity {

    private String memberId;
    private String fundingId;

    protected FundingAccessJpaEntity() {
    }

    FundingAccessJpaEntity(String memberId, String fundingId) {
        this.memberId = memberId;
        this.fundingId = fundingId;
    }
}
