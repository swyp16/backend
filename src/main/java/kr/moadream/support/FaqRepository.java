package kr.moadream.support;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

interface FaqRepository extends Repository<Faq, String> {

    List<Faq> findAllByOrderByDisplayOrderAscIdAsc();

    List<Faq> findAllByVisibleTrueOrderByDisplayOrderAscIdAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Faq> findById(String id);
}
