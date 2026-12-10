package kr.moadream.terms.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.common.persistence.BaseEntity;

@Entity
@Table(name = "member_terms_agreements")
class MemberTermsAgreementJpaEntity extends BaseEntity {

    @Column(name = "member_id", nullable = false, updatable = false, length = 12)
    private String memberId;

    @Column(name = "terms_id", nullable = false, updatable = false, length = 12)
    private String termsId;

    @Column(name = "agreed_at", nullable = false, updatable = false)
    private Instant agreedAt;

    protected MemberTermsAgreementJpaEntity() {
    }

    MemberTermsAgreementJpaEntity(String memberId, String termsId, Instant agreedAt) {
        this.memberId = memberId;
        this.termsId = termsId;
        this.agreedAt = agreedAt;
    }
}
