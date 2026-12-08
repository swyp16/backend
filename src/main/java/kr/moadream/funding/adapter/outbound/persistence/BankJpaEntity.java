package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.funding.domain.Bank;

/** 읽기만 한다. 행은 마이그레이션으로 넣고 고친다. */
@Entity
@Table(name = "banks")
class BankJpaEntity extends BaseEntity {

    @Column(name = "code")
    private String code;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "sort_order")
    private int sortOrder;

    protected BankJpaEntity() {
    }

    Bank toDomain() {
        return new Bank(code, displayName);
    }
}
