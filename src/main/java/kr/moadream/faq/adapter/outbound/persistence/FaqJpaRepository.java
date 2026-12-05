package kr.moadream.faq.adapter.outbound.persistence;

import java.util.List;
import org.springframework.data.repository.Repository;

interface FaqJpaRepository extends Repository<FaqJpaEntity, String> {

    List<FaqJpaEntity> findAllByVisibleTrueOrderByDisplayOrderAscIdAsc();
}
