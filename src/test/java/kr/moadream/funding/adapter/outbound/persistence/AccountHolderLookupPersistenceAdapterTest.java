package kr.moadream.funding.adapter.outbound.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.crypto.FieldCipher;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class AccountHolderLookupPersistenceAdapterTest {

    @Autowired
    AccountHolderLookupRecordPort records;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FieldCipher cipher;

    @Autowired
    Clock clock;

    @BeforeEach
    void members() {
        // 조회 기록은 members 를 참조한다. 테스트끼리 DB 를 같이 쓰므로 이미 있으면 넘어간다.
        for (String id : List.of("member000001", "member000002", "member000003", "member000004")) {
            jdbc.sql("""
                    INSERT INTO members (id, provider, name, terms_agreed_at, created_at, updated_at)
                    VALUES (?, 'KAKAO', '테스트', now(), now(), now())
                    ON CONFLICT (id) DO NOTHING
                    """).param(id).update();
        }
    }

    @Test
    void 계좌번호와_예금주는_암호문으로_저장한다() {
        String id = records.saveVerified(new AccountHolderLookup("member000001", "004", "12345678901234", "홍길동"));

        Map<String, Object> row = jdbc.sql("SELECT * FROM account_holder_lookups WHERE id = ?")
                .param(id).query().singleRow();

        assertThat(id).matches("[0-9A-Za-z]{12}");
        assertThat(row.get("member_id")).isEqualTo("member000001");
        assertThat(row.get("result")).isEqualTo("VERIFIED");
        assertThat(row.get("bank_code")).isEqualTo("004");
        assertThat(row.get("used_at")).isNull();
        assertThat((String) row.get("account_number")).doesNotContain("12345678901234");
        assertThat((String) row.get("holder_name")).doesNotContain("홍길동");
        assertThat(cipher.decrypt((String) row.get("account_number"))).isEqualTo("12345678901234");
        assertThat(cipher.decrypt((String) row.get("holder_name"))).isEqualTo("홍길동");
    }

    @Test
    void 계좌_없음은_계좌번호_없이_저장한다() {
        records.saveNotFound("member000002", "088");

        Map<String, Object> row = jdbc.sql("SELECT * FROM account_holder_lookups WHERE member_id = ?")
                .param("member000002").query().singleRow();

        assertThat(row.get("result")).isEqualTo("NOT_FOUND");
        assertThat(row.get("bank_code")).isEqualTo("088");
        assertThat(row.get("account_number")).isNull();
        assertThat(row.get("holder_name")).isNull();
    }

    @Test
    void 회원별로_기준_시각부터의_기록을_센다() {
        Instant before = Instant.now(clock);
        records.saveVerified(new AccountHolderLookup("member000003", "004", "12345678901234", "홍길동"));
        records.saveNotFound("member000003", "004");
        records.saveNotFound("member000004", "004");

        assertThat(records.countSince("member000003", before.minus(Duration.ofMinutes(1)))).isEqualTo(2);
        assertThat(records.countSince("member000003", Instant.now(clock).plus(Duration.ofMinutes(1)))).isZero();
        assertThat(records.countSince("member000005", before.minus(Duration.ofMinutes(1)))).isZero();
    }
}
