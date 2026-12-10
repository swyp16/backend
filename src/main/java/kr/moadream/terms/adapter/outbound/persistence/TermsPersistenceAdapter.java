package kr.moadream.terms.adapter.outbound.persistence;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.terms.application.port.outbound.TermsPort;
import kr.moadream.terms.domain.Terms;
import kr.moadream.terms.domain.TermsType;
import org.springframework.stereotype.Component;

@Component
class TermsPersistenceAdapter implements TermsPort {

    private final TermsJpaRepository terms;
    private final MemberTermsAgreementJpaRepository agreements;

    TermsPersistenceAdapter(TermsJpaRepository terms, MemberTermsAgreementJpaRepository agreements) {
        this.terms = terms;
        this.agreements = agreements;
    }

    @Override
    public List<Terms> findActive() {
        return terms.findAllByActiveTrue().stream().map(TermsJpaEntity::toDomain).toList();
    }

    @Override
    public boolean hasAgreed(String memberId, String termsId) {
        return agreements.existsByMemberIdAndTermsId(memberId, termsId);
    }

    @Override
    public void saveAgreement(String memberId, String termsId, Instant agreedAt) {
        agreements.save(new MemberTermsAgreementJpaEntity(memberId, termsId, agreedAt));
    }

    @Override
    public Terms insertNextActive(TermsType type, String content, LocalDate effectiveDate) {
        // 부분 unique 인덱스 때문에 이전 버전을 내린 UPDATE가 새 버전 INSERT보다 먼저 나가야 한다.
        terms.findByTypeAndActiveTrue(type).ifPresent(TermsJpaEntity::deactivate);
        terms.flush();
        int next = terms.findFirstByTypeOrderByVersionDesc(type).map(found -> found.version() + 1).orElse(1);
        return terms.saveAndFlush(new TermsJpaEntity(type, next, content, effectiveDate)).toDomain();
    }
}
