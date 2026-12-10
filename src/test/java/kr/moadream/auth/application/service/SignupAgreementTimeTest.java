package kr.moadream.auth.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.inbound.SignupUseCase;
import kr.moadream.auth.application.port.inbound.SocialProfile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SignupAgreementTimeTest {

    @Autowired
    SignupUseCase signup;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void 가입_한_번의_동의_시각은_회원과_동의_기록이_같다() {
        jdbc.update("TRUNCATE TABLE members CASCADE");
        jdbc.update("TRUNCATE TABLE terms CASCADE");
        jdbc.update("INSERT INTO terms VALUES ('TermsOfServ1', 'TERMS_OF_SERVICE', 1, '이용약관', '2026-12-20', true, now(), now()),"
                + " ('PrivacyCons1', 'PRIVACY_CONSENT', 1, '수집 동의', '2026-12-20', true, now(), now())");

        signup.signup(new SocialProfile("KAKAO", "time-check", null, "유나"), "유나");

        assertThat(jdbc.queryForList("SELECT a.agreed_at = m.terms_agreed_at FROM member_terms_agreements a "
                + "JOIN members m ON m.id = a.member_id", Boolean.class)).containsExactly(true, true);
    }
}
