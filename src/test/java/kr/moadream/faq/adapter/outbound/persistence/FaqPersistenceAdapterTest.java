package kr.moadream.faq.adapter.outbound.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import kr.moadream.TestcontainersConfiguration;
import kr.moadream.faq.application.port.outbound.FaqPort;
import kr.moadream.faq.domain.Faq;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FaqPersistenceAdapterTest {

    @Autowired
    FaqPort faqs;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @Transactional
    void 저장된_FAQ의_모든_필드를_도메인_객체로_읽는다() {
        jdbc.update("""
                INSERT INTO faqs (id, created_at, updated_at, question, answer, display_order, visible)
                VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, ?, ?, ?)
                """, "000000000042", "선물은 어디서 확인하나요?", "마이페이지에서 확인할 수 있어요.", 42, true);

        assertThat(faqs.findVisibleInDisplayOrder()).containsExactly(
                new Faq("000000000042", "선물은 어디서 확인하나요?", "마이페이지에서 확인할 수 있어요.", 42, true));
    }
}
