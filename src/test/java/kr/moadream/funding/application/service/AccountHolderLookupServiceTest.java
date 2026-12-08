package kr.moadream.funding.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import kr.moadream.funding.application.port.inbound.AccountHolderLookupView;
import kr.moadream.funding.application.port.inbound.AccountLookupInProgressException;
import kr.moadream.funding.application.port.inbound.AccountLookupLimitExceededException;
import kr.moadream.funding.application.port.inbound.BankNotSupportedException;
import kr.moadream.funding.application.port.outbound.AccountHolderLookupRecordPort;
import kr.moadream.funding.application.port.outbound.AccountHolderPort;
import kr.moadream.funding.application.port.outbound.AccountHolderPort.Outcome;
import kr.moadream.funding.application.port.outbound.LoadBanksPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.AccountHolderResult;
import kr.moadream.funding.domain.Bank;
import org.junit.jupiter.api.Test;

class AccountHolderLookupServiceTest {

    private static final String MEMBER = "member000001";
    private static final String ACCOUNT = "12345678901234";

    /** 12/6 23:00 KST. */
    private Instant now = Instant.parse("2026-12-06T14:00:00Z");
    private final Clock clock = new Clock() {
        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return Clock.fixed(now, zone);
        }

        @Override
        public Instant instant() {
            return now;
        }
    };
    private final Records records = new Records();
    private final LoadBanksPort banks = new LoadBanksPort() {
        @Override
        public List<Bank> loadAll() {
            return List.of(new Bank("004", "국민"));
        }

        @Override
        public boolean exists(String code) {
            return "004".equals(code);
        }
    };
    private int calls;

    @Test
    void 확인되면_조회_기록을_저장하고_ID를_준다() {
        AccountHolderLookupView view = service((bank, account) -> Outcome.verified("홍길동"))
                .lookup(MEMBER, "004", ACCOUNT);

        assertThat(view).isEqualTo(
                new AccountHolderLookupView(AccountHolderResult.VERIFIED, "홍길동", "lookup000001"));
        assertThat(records.verified).containsExactly(new AccountHolderLookup(MEMBER, "004", ACCOUNT, "홍길동"));
    }

    @Test
    void 목록에_없는_은행은_조회하지_않고_거절한다() {
        AccountHolderLookupService service = service((bank, account) -> {
            calls++;
            return Outcome.verified("홍길동");
        });

        assertThatThrownBy(() -> service.lookup(MEMBER, "999", ACCOUNT))
                .isInstanceOf(BankNotSupportedException.class);
        assertThat(calls).isZero();
        assertThat(records.rows).isEmpty();
    }

    @Test
    void 긴_예금주_이름은_앞_50자만_저장하고_응답한다() {
        String longName = "가".repeat(60);

        AccountHolderLookupView view = service((bank, account) -> Outcome.verified(longName))
                .lookup(MEMBER, "004", ACCOUNT);

        assertThat(view.result()).isEqualTo(AccountHolderResult.VERIFIED);
        assertThat(view.holderName()).isEqualTo("가".repeat(50));
        assertThat(records.verified.getFirst().holderName()).isEqualTo("가".repeat(50));
    }

    @Test
    void 긴_이름을_자를_때_두_칸짜리_글자를_반으로_나누지_않는다() {
        String pair = "\uD840\uDC00";

        assertThat(AccountHolderLookup.fitHolderName("가".repeat(49) + pair + "나")).isEqualTo("가".repeat(49));
        assertThat(AccountHolderLookup.fitHolderName("가".repeat(48) + pair + "나"))
                .isEqualTo("가".repeat(48) + pair);
        assertThat(AccountHolderLookup.fitHolderName("가".repeat(48) + pair)).isEqualTo("가".repeat(48) + pair);
    }

    @Test
    void 계좌_없음은_횟수만_남기고_조회_불가는_남기지_않는다() {
        assertThat(service((bank, account) -> Outcome.notFound()).lookup(MEMBER, "004", ACCOUNT))
                .isEqualTo(new AccountHolderLookupView(AccountHolderResult.NOT_FOUND, null, null));
        assertThat(records.rows).hasSize(1);

        assertThat(service((bank, account) -> Outcome.unavailable()).lookup(MEMBER, "004", ACCOUNT))
                .isEqualTo(new AccountHolderLookupView(AccountHolderResult.UNAVAILABLE, null, null));
        assertThat(records.rows).hasSize(1);
        assertThat(records.verified).isEmpty();
    }

    @Test
    void 하루_5회를_넘으면_조회하지_않고_거절한다() {
        AccountHolderLookupService service = service((bank, account) ->
                calls++ % 2 == 0 ? Outcome.verified("홍길동") : Outcome.notFound());
        for (int i = 0; i < 5; i++) {
            service.lookup(MEMBER, "004", ACCOUNT);
        }

        assertThatThrownBy(() -> service.lookup(MEMBER, "004", ACCOUNT))
                .isInstanceOf(AccountLookupLimitExceededException.class);
        assertThat(calls).isEqualTo(5);

        // 다른 회원은 따로 센다.
        service.lookup("member000002", "004", ACCOUNT);
        assertThat(calls).isEqualTo(6);
    }

    @Test
    void 조회_불가는_횟수에_넣지_않는다() {
        AccountHolderLookupService service = service((bank, account) -> Outcome.unavailable());

        for (int i = 0; i < 10; i++) {
            assertThat(service.lookup(MEMBER, "004", ACCOUNT).result()).isEqualTo(AccountHolderResult.UNAVAILABLE);
        }
    }

    @Test
    void 횟수는_KST_자정에_다시_센다() {
        AccountHolderLookupService service = service((bank, account) -> Outcome.verified("홍길동"));
        for (int i = 0; i < 5; i++) {
            service.lookup(MEMBER, "004", ACCOUNT);
        }

        now = Instant.parse("2026-12-06T14:59:59Z"); // 12/6 23:59:59 KST
        assertThatThrownBy(() -> service.lookup(MEMBER, "004", ACCOUNT))
                .isInstanceOf(AccountLookupLimitExceededException.class);

        now = Instant.parse("2026-12-06T15:00:00Z"); // 12/7 00:00 KST
        assertThat(service.lookup(MEMBER, "004", ACCOUNT).result()).isEqualTo(AccountHolderResult.VERIFIED);
    }

    @Test
    void 조회_중에_같은_회원이_또_요청하면_거절하고_끝나면_다시_받는다() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AccountHolderLookupService service = service((bank, account) -> {
            entered.countDown();
            await(release);
            return Outcome.verified("홍길동");
        });

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<AccountHolderLookupView> first = executor.submit(() -> service.lookup(MEMBER, "004", ACCOUNT));
            assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();

            assertThatThrownBy(() -> service.lookup(MEMBER, "004", ACCOUNT))
                    .isInstanceOf(AccountLookupInProgressException.class);
            assertThat(records.rows).isEmpty();

            release.countDown();
            assertThat(first.get(5, TimeUnit.SECONDS).result()).isEqualTo(AccountHolderResult.VERIFIED);
        }

        assertThat(service.lookup(MEMBER, "004", ACCOUNT).result()).isEqualTo(AccountHolderResult.VERIFIED);
        assertThat(records.rows).hasSize(2);
    }

    @Test
    void 다른_회원의_조회는_막지_않는다() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AccountHolderLookupService service = service((bank, account) -> {
            if (account.equals(ACCOUNT)) {
                entered.countDown();
                await(release);
            }
            return Outcome.verified("홍길동");
        });

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            executor.submit(() -> service.lookup(MEMBER, "004", ACCOUNT));
            assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();

            assertThat(service.lookup("member000002", "004", "1111222233").result())
                    .isEqualTo(AccountHolderResult.VERIFIED);
            release.countDown();
        }
    }

    @Test
    void 조회가_예외로_끝나거나_횟수를_넘어도_다음_요청을_받는다() {
        AccountHolderLookupService failing = service((bank, account) -> {
            throw new IllegalStateException("boom");
        });

        assertThatThrownBy(() -> failing.lookup(MEMBER, "004", ACCOUNT)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> failing.lookup(MEMBER, "004", ACCOUNT)).isInstanceOf(IllegalStateException.class);

        for (int i = 0; i < 5; i++) {
            records.saveNotFound(MEMBER, "004");
        }
        assertThatThrownBy(() -> failing.lookup(MEMBER, "004", ACCOUNT))
                .isInstanceOf(AccountLookupLimitExceededException.class);
        assertThatThrownBy(() -> failing.lookup(MEMBER, "004", ACCOUNT))
                .isInstanceOf(AccountLookupLimitExceededException.class);
    }

    private AccountHolderLookupService service(AccountHolderPort port) {
        return new AccountHolderLookupService(port, records, banks, clock);
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** 메모리에 두는 조회 기록. */
    private final class Records implements AccountHolderLookupRecordPort {

        private record Row(String memberId, Instant createdAt) {
        }

        private final List<Row> rows = new ArrayList<>();
        private final List<AccountHolderLookup> verified = new ArrayList<>();

        @Override
        public synchronized String saveVerified(AccountHolderLookup lookup) {
            rows.add(new Row(lookup.memberId(), now));
            verified.add(lookup);
            return "lookup00000" + verified.size();
        }

        @Override
        public synchronized void saveNotFound(String memberId, String bankCode) {
            rows.add(new Row(memberId, now));
        }

        @Override
        public synchronized long countSince(String memberId, Instant since) {
            return rows.stream()
                    .filter(row -> row.memberId().equals(memberId) && !row.createdAt().isBefore(since))
                    .count();
        }
    }
}
