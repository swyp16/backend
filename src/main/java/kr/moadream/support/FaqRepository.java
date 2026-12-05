package kr.moadream.support;

import java.util.List;
import org.springframework.data.repository.Repository;

interface FaqRepository extends Repository<Faq, String> {

    List<Faq> findAllByVisibleTrueOrderByDisplayOrderAscIdAsc();
}
