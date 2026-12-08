package kr.moadream.funding.adapter.outbound.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.funding.application.port.outbound.LoadBanksPort;
import kr.moadream.funding.domain.Bank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * 마이그레이션이 넣은 금융기관 코드를 읽는다.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BankPersistenceAdapterTest {

    @Autowired
    LoadBanksPort banks;

    @Autowired
    JdbcClient jdbc;

    @Test
    void 금융기관을_정한_순서로_읽는다() {
        List<Bank> all = banks.loadAll();

        assertThat(all).hasSize(63);
        assertThat(all.subList(0, 3)).containsExactly(
                new Bank("088", "신한은행"), new Bank("035", "제주은행"), new Bank("004", "KB국민은행"));
        assertThat(all).contains(new Bank("090", "카카오뱅크"), new Bank("050", "저축은행"), new Bank("264", "키움증권"));
    }

    @Test
    void 목록에_있는_코드인지_확인한다() {
        assertThat(banks.exists("004")).isTrue();
        assertThat(banks.exists("999")).isFalse();
    }

    @Test
    void 코드는_숫자_3자리이고_순서가_겹치지_않는다() {
        Long badCodes = jdbc.sql("SELECT count(*) FROM banks WHERE code !~ '^[0-9]{3}$'").query(Long.class).single();
        Long orders = jdbc.sql("SELECT count(DISTINCT sort_order) FROM banks").query(Long.class).single();

        assertThat(badCodes).isZero();
        assertThat(orders).isEqualTo(63L);
    }
}
