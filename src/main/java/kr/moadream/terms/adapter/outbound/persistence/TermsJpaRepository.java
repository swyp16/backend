package kr.moadream.terms.adapter.outbound.persistence;

import java.util.List;
import java.util.Optional;
import kr.moadream.terms.domain.TermsType;
import org.springframework.data.repository.Repository;

interface TermsJpaRepository extends Repository<TermsJpaEntity, String> {

    List<TermsJpaEntity> findAllByActiveTrue();

    Optional<TermsJpaEntity> findByTypeAndActiveTrue(TermsType type);

    Optional<TermsJpaEntity> findFirstByTypeOrderByVersionDesc(TermsType type);

    TermsJpaEntity saveAndFlush(TermsJpaEntity terms);

    void flush();
}
