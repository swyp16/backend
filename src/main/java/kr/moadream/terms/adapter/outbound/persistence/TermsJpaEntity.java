package kr.moadream.terms.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.terms.domain.Terms;
import kr.moadream.terms.domain.TermsType;

@Entity
@Table(name = "terms")
class TermsJpaEntity extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private TermsType type;

    @Column(nullable = false, updatable = false)
    private int version;

    @Column(nullable = false, updatable = false, columnDefinition = "text")
    private String content;

    @Column(name = "effective_date", nullable = false, updatable = false)
    private LocalDate effectiveDate;

    @Column(nullable = false)
    private boolean active;

    protected TermsJpaEntity() {
    }

    TermsJpaEntity(TermsType type, int version, String content, LocalDate effectiveDate) {
        this.type = type;
        this.version = version;
        this.content = content;
        this.effectiveDate = effectiveDate;
        this.active = true;
    }

    int version() {
        return version;
    }

    void deactivate() {
        active = false;
    }

    Terms toDomain() {
        return new Terms(getId(), type, version, content, effectiveDate);
    }
}
