package kr.moadream.faq.adapter.outbound.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

interface FaqJpaRepository extends Repository<FaqJpaEntity, String> {

    List<FaqJpaEntity> findAllByVisibleTrueOrderByDisplayOrderAscIdAsc();

    List<FaqJpaEntity> findAllByOrderByDisplayOrderAscIdAsc();

    Optional<FaqJpaEntity> findFirstByOrderByDisplayOrderDesc();
}
