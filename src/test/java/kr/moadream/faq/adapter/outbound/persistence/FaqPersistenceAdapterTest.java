package kr.moadream.faq.adapter.outbound.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.faq.application.port.inbound.ManageFaqUseCase;
import kr.moadream.faq.application.port.inbound.ReadAdminFaqUseCase;
import kr.moadream.faq.application.port.outbound.FaqPort;
import kr.moadream.faq.domain.Faq;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FaqPersistenceAdapterTest {

    @Autowired
    FaqPort faqs;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ManageFaqUseCase manageFaqs;

    @Autowired
    ReadAdminFaqUseCase adminFaqs;

    @Autowired
    TransactionTemplate transactions;

    @Test
    @Transactional
    void 저장된_FAQ의_모든_필드를_도메인_객체로_읽는다() {
        jdbc.update("""
                INSERT INTO faqs (id, created_at, updated_at, question, answer, display_order, visible)
                VALUES (?, '2026-12-01T00:00:00Z', '2026-12-02T00:00:00Z', ?, ?, ?, ?)
                """, "000000000042", "선물은 어디서 확인하나요?", "마이페이지에서 확인할 수 있어요.", 42, true);

        assertThat(faqs.findVisibleInDisplayOrder()).containsExactly(
                new Faq("000000000042", "선물은 어디서 확인하나요?", "마이페이지에서 확인할 수 있어요.", 42, true,
                        Instant.parse("2026-12-02T00:00:00Z")));
    }

    @Test
    void 등록을_롤백하면_행과_표시_순서_할당이_남지_않는다() {
        Faq rolledBack = transactions.execute(status -> {
            Faq faq = manageFaqs.registerFaq("롤백할 질문", "답변");
            assertThat(jdbc.queryForObject("""
                    SELECT EXISTS (
                        SELECT 1 FROM pg_locks
                        WHERE locktype = 'advisory' AND pid = pg_backend_pid() AND granted
                    )
                    """, Boolean.class)).isTrue();
            status.setRollbackOnly();
            return faq;
        });

        assertThat(rolledBack).isNotNull();
        assertThat(adminFaqs.listAdminFaqs()).noneMatch(faq -> faq.id().equals(rolledBack.id()));
        transactions.executeWithoutResult(status -> {
            assertThat(manageFaqs.registerFaq("재시도 질문", "답변").displayOrder())
                    .isEqualTo(rolledBack.displayOrder());
            status.setRollbackOnly();
        });
    }

    @Test
    void 동시에_등록하더라도_숨긴_항목_뒤에_서로_다른_표시_순서를_할당한다() throws Exception {
        String prefix = "FAQ 동시 등록 테스트 ";
        try {
            Faq existing = manageFaqs.registerFaq(prefix + "기존", "답변");
            Faq hidden = manageFaqs.changeVisibility(existing.id(), false);
            CyclicBarrier start = new CyclicBarrier(2);
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                var first = executor.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return manageFaqs.registerFaq(prefix + "첫 요청", "답변");
                });
                var second = executor.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return manageFaqs.registerFaq(prefix + "둘째 요청", "답변");
                });
                try {
                    Faq firstSaved = first.get(10, TimeUnit.SECONDS);
                    Faq secondSaved = second.get(10, TimeUnit.SECONDS);

                    assertThat(List.of(firstSaved, secondSaved)).extracting(Faq::displayOrder)
                            .containsExactlyInAnyOrder(existing.displayOrder() + 1, existing.displayOrder() + 2);
                    assertThat(adminFaqs.listAdminFaqs()).contains(hidden, firstSaved, secondSaved);
                } finally {
                    first.cancel(true);
                    second.cancel(true);
                }
            }
        } finally {
            jdbc.update("DELETE FROM faqs WHERE question LIKE ?", prefix + "%");
        }
    }

    @Test
    void DB는_음수_표시_순서를_거절한다() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO faqs (id, created_at, updated_at, question, answer, display_order)
                VALUES ('000000000099', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '질문', '답변', -1)
                """)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
