package kr.moadream.funding.application.service;

import static kr.moadream.funding.application.service.FakeFundingEntryPorts.funding;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.Policy;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.funding.application.port.inbound.ParticipationCodeInvalidException;
import kr.moadream.funding.application.port.inbound.ParticipationCodeLockedException;
import kr.moadream.funding.application.port.inbound.SubmitParticipationCodeUseCase;
import kr.moadream.funding.application.port.outbound.ParticipationCodeAttemptPort;
import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * 실제 DB(회원 행 잠금, participation_code_attempts)와 실제 HTTP 경로(보안 필터, FundingEntryController)로 확인한다.
 * 펀딩 조회와 접근 권한은 14-58 전이라 메모리 포트로 대신한다. FundingEntryService 를 빈으로 등록하므로
 * 이 컨텍스트에서는 실제 컨트롤러가 404 대신 서비스를 부른다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, FundingEntryIntegrationTest.Config.class})
class FundingEntryIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");
    static final MutableClock CLOCK = new MutableClock(NOW);

    @Autowired
    SubmitParticipationCodeUseCase codes;

    @Autowired
    ParticipationCodeAttemptPort attempts;

    @Autowired
    WithdrawMemberUseCase withdraw;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    FakeFundingEntryPorts fundings;

    private String memberId;

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        FakeFundingEntryPorts fakeFundingEntryPorts() {
            FakeFundingEntryPorts ports = new FakeFundingEntryPorts();
            ports.add(funding("SecretOpen01", "Owner0000001", FundingType.SURPRISE, FundingStatus.IN_PROGRESS,
                    LocalDate.parse("2026-12-20")), "SEC001");
            return ports;
        }

        @Bean
        FundingEntryService fundingEntryService(FakeFundingEntryPorts ports, ParticipationCodeAttemptPort attempts,
                LockMemberUseCase lockMember) {
            return new FundingEntryService(ports, ports, attempts, lockMember,
                    new FundingProgressCalculator(CLOCK), CLOCK);
        }
    }

    @BeforeEach
    void member() {
        CLOCK.set(NOW);
        memberId = NanoId.generate();
        jdbc.sql("""
                INSERT INTO members (id, provider, name, terms_agreed_at, created_at, updated_at)
                VALUES (?, 'KAKAO', '테스트', now(), now(), now())
                """).param(memberId).update();
    }

    @Test
    void 동시에_틀려도_오입력_횟수가_빠지지_않는다() throws Exception {
        int requests = Policy.PARTICIPATION_CODE_MAX_FAILURES + 3;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                Callable<String> submit = () -> {
                    start.await();
                    try {
                        codes.submit(memberId, "WRONG1", null);
                        return "OK";
                    } catch (ParticipationCodeInvalidException e) {
                        return "INVALID";
                    } catch (ParticipationCodeLockedException e) {
                        return "LOCKED";
                    }
                };
                results.add(pool.submit(submit));
            }
            start.countDown();
            List<String> outcomes = new ArrayList<>();
            for (Future<String> result : results) {
                outcomes.add(result.get());
            }

            // 한 줄로 서서 처리되므로 정책 횟수째에 잠기고, 그 뒤 요청은 횟수를 늘리지 않고 잠금으로 끝난다.
            Map<String, Long> counts = outcomes.stream()
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
            assertThat(counts).containsExactlyInAnyOrderEntriesOf(Map.of(
                    "INVALID", (long) Policy.PARTICIPATION_CODE_MAX_FAILURES - 1,
                    "LOCKED", (long) requests - Policy.PARTICIPATION_CODE_MAX_FAILURES + 1));
            assertThat(storedFailureCount()).isEqualTo(Policy.PARTICIPATION_CODE_MAX_FAILURES);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void 틀린_기록은_오류를_돌려줘도_DB에_남고_잠금_시간이_지나면_풀린다() {
        for (int i = 1; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            assertThatThrownBy(() -> codes.submit(memberId, "WRONG1", null))
                    .isInstanceOf(ParticipationCodeInvalidException.class);
        }
        assertThat(storedFailureCount()).isEqualTo(Policy.PARTICIPATION_CODE_MAX_FAILURES - 1);
        assertThatThrownBy(() -> codes.submit(memberId, "WRONG1", null))
                .isInstanceOf(ParticipationCodeLockedException.class);
        assertThat(jdbc.sql("SELECT locked_until FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(OffsetDateTime.class).single().toInstant())
                .isEqualTo(NOW.plus(Policy.PARTICIPATION_CODE_LOCK));

        CLOCK.set(NOW.plus(Policy.PARTICIPATION_CODE_LOCK).minusSeconds(1));
        assertThatThrownBy(() -> codes.submit(memberId, "SEC001", null))
                .isInstanceOfSatisfying(ParticipationCodeLockedException.class,
                        locked -> assertThat(locked.remainingSeconds()).isEqualTo(1));

        CLOCK.set(NOW.plus(Policy.PARTICIPATION_CODE_LOCK));
        assertThat(codes.submit(memberId, "SEC001", null).result()).isEqualTo(CodeEntryResult.DETAIL);
        assertThat(storedFailureCount()).isZero();
    }

    @Test
    void 잠금이_끝난_뒤_틀리면_DB의_횟수가_새_시도의_1번째다() {
        for (int i = 1; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            assertThatThrownBy(() -> codes.submit(memberId, "WRONG1", null))
                    .isInstanceOf(ParticipationCodeInvalidException.class);
        }
        assertThatThrownBy(() -> codes.submit(memberId, "WRONG1", null))
                .isInstanceOf(ParticipationCodeLockedException.class);

        CLOCK.set(NOW.plus(Policy.PARTICIPATION_CODE_LOCK));
        assertThatThrownBy(() -> codes.submit(memberId, "WRONG1", null))
                .isInstanceOf(ParticipationCodeInvalidException.class);

        assertThat(storedFailureCount()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT locked_until IS NULL FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(Boolean.class).single()).isTrue();
    }

    @Test
    void 없는_펀딩과_권한_없는_친구_몰래_펀딩의_입장_응답은_상태와_본문_전체가_같다() throws Exception {
        RequestPostProcessor friend = authentication(
                UsernamePasswordAuthenticationToken.authenticated(memberId, null, List.of()));

        MvcTestResult missing = mvc.get().uri("/v1/fundings/{fundingId}/entry", "NoSuchFund01").with(friend)
                .exchange();
        MvcTestResult hidden = mvc.get().uri("/v1/fundings/{fundingId}/entry", "SecretOpen01").with(friend)
                .exchange();

        assertThat(missing).hasStatusOk();
        assertThat(hidden.getResponse().getStatus()).isEqualTo(missing.getResponse().getStatus());
        assertThat(hidden.getResponse().getContentType()).isEqualTo(missing.getResponse().getContentType());
        assertThat(hidden.getResponse().getContentAsString())
                .isEqualTo(missing.getResponse().getContentAsString())
                .isEqualTo("{\"fundingId\":null,\"result\":\"CODE_REQUIRED\",\"role\":null,\"status\":null}");

        // 같은 회원이라도 권한이 생기면 응답이 달라진다. 위 비교가 우연히 같은 값이 아님을 확인한다.
        fundings.grant(memberId, "SecretOpen01");
        assertThat(mvc.get().uri("/v1/fundings/{fundingId}/entry", "SecretOpen01").with(friend))
                .hasStatusOk()
                .bodyJson().extractingPath("$.result").isEqualTo("DETAIL");
    }

    @Test
    void 탈퇴하면_오입력_기록을_지운다() {
        assertThatThrownBy(() -> codes.submit(memberId, "WRONG1", null))
                .isInstanceOf(ParticipationCodeInvalidException.class);

        withdraw.withdraw(memberId);

        assertThat(jdbc.sql("SELECT count(*) FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(Long.class).single()).isZero();
    }

    private int storedFailureCount() {
        return jdbc.sql("SELECT failure_count FROM participation_code_attempts WHERE member_id = ?")
                .param(memberId).query(Integer.class).single();
    }
}
