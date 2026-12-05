package kr.moadream.common.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Table;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.persistence.BaseEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 실제 DB 에 저장해서 컬럼에는 암호문이 들어가고 엔티티로는 평문을 읽는지 확인한다.
 * 테이블은 테스트 전용 마이그레이션(src/test/resources/db/migration)이 만든다.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class EncryptedStringConverterTest {

    private static final String ACCOUNT = "110123456789";

    @Autowired
    EntityManager em;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FieldCipher cipher;

    @Test
    void 컬럼에는_암호문을_저장하고_엔티티로는_평문을_읽는다() {
        String id = tx.execute(status -> {
            Sample sample = new Sample(ACCOUNT);
            em.persist(sample);
            return sample.getId();
        });

        String stored = jdbc.sql("SELECT account_number FROM encrypted_column_sample WHERE id = ?")
                .param(id).query(String.class).single();
        Sample loaded = tx.execute(status -> em.find(Sample.class, id));

        assertThat(stored).doesNotContain(ACCOUNT);
        assertThat(cipher.decrypt(stored)).isEqualTo(ACCOUNT);
        assertThat(loaded.accountNumber).isEqualTo(ACCOUNT);
    }

    @Test
    void null은_null로_저장한다() {
        String id = tx.execute(status -> {
            Sample sample = new Sample(null);
            em.persist(sample);
            return sample.getId();
        });

        Long nulls = jdbc.sql("SELECT count(*) FROM encrypted_column_sample WHERE id = ? AND account_number IS NULL")
                .param(id).query(Long.class).single();

        assertThat(nulls).isEqualTo(1L);
    }

    @Entity
    @Table(name = "encrypted_column_sample")
    static class Sample extends BaseEntity {

        @Convert(converter = EncryptedStringConverter.class)
        @Column(name = "account_number")
        private String accountNumber;

        protected Sample() {
        }

        Sample(String accountNumber) {
            this.accountNumber = accountNumber;
        }
    }
}
