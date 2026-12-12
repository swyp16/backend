package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.common.crypto.EncryptedStringConverter;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.funding.application.port.inbound.FundingOpeningException;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.AccountHolderResult;

@Entity
@Table(name = "account_holder_lookups")
class AccountHolderLookupJpaEntity extends BaseEntity {

    @Column(name = "member_id")
    private String memberId;

    @Enumerated(EnumType.STRING)
    @Column(name = "result")
    private AccountHolderResult result;

    @Column(name = "bank_code")
    private String bankCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "account_number")
    private String accountNumber;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "holder_name")
    private String holderName;

    /** 이 기록으로 펀딩을 연 시각. 아직 쓰지 않았으면 null 이다. */
    @Column(name = "used_at")
    private Instant usedAt;

    protected AccountHolderLookupJpaEntity() {
    }

    AccountHolderLookup consume(Instant now) {
        if (result != AccountHolderResult.VERIFIED || usedAt != null) {
            throw FundingOpeningException.lookupUnavailable();
        }
        usedAt = now;
        return new AccountHolderLookup(memberId, bankCode, accountNumber, holderName);
    }

    static AccountHolderLookupJpaEntity notFound(String memberId, String bankCode) {
        AccountHolderLookupJpaEntity entity = new AccountHolderLookupJpaEntity();
        entity.result = AccountHolderResult.NOT_FOUND;
        entity.memberId = memberId;
        entity.bankCode = bankCode;
        return entity;
    }

    static AccountHolderLookupJpaEntity verified(AccountHolderLookup lookup) {
        AccountHolderLookupJpaEntity entity = new AccountHolderLookupJpaEntity();
        entity.result = AccountHolderResult.VERIFIED;
        entity.memberId = lookup.memberId();
        entity.bankCode = lookup.bankCode();
        entity.accountNumber = lookup.accountNumber();
        entity.holderName = lookup.holderName();
        return entity;
    }
}
