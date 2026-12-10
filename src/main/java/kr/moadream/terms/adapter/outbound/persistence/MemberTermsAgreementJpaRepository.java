package kr.moadream.terms.adapter.outbound.persistence;

import org.springframework.data.repository.Repository;

interface MemberTermsAgreementJpaRepository extends Repository<MemberTermsAgreementJpaEntity, String> {

    boolean existsByMemberIdAndTermsId(String memberId, String termsId);

    MemberTermsAgreementJpaEntity save(MemberTermsAgreementJpaEntity agreement);
}
