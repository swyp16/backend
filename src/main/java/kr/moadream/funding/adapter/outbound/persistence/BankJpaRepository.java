package kr.moadream.funding.adapter.outbound.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface BankJpaRepository extends JpaRepository<BankJpaEntity, String> {

    List<BankJpaEntity> findAllByOrderBySortOrderAsc();

    boolean existsByCode(String code);

    Optional<BankJpaEntity> findByCode(String code);
}
