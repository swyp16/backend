package kr.moadream.funding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import kr.moadream.common.Policy;
import org.junit.jupiter.api.Test;

class ParticipationCodeAttemptTest {

    private static final Instant NOW = Instant.parse("2026-12-10T03:00:00Z");

    @Test
    void 정책_횟수_전까지는_잠기지_않는다() {
        ParticipationCodeAttempt attempt = ParticipationCodeAttempt.NONE;
        for (int i = 1; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            attempt = attempt.fail(NOW);
            assertThat(attempt.failureCount()).isEqualTo(i);
            assertThat(attempt.isLocked(NOW)).isFalse();
        }
    }

    @Test
    void 정책_횟수째_오입력에_잠기고_잠금_시간이_지나면_풀린다() {
        ParticipationCodeAttempt attempt = failTimes(Policy.PARTICIPATION_CODE_MAX_FAILURES);
        Instant unlock = NOW.plus(Policy.PARTICIPATION_CODE_LOCK);

        assertThat(attempt.isLocked(NOW)).isTrue();
        assertThat(attempt.remainingLock(NOW)).isEqualTo(Policy.PARTICIPATION_CODE_LOCK);
        assertThat(attempt.isLocked(unlock.minusNanos(1000))).isTrue();
        assertThat(attempt.isLocked(unlock)).isFalse();
        assertThat(attempt.remainingLock(unlock)).isEqualTo(Duration.ZERO);
    }

    @Test
    void 잠금이_끝난_뒤의_오입력은_새_시도의_1번째다() {
        Instant later = NOW.plus(Policy.PARTICIPATION_CODE_LOCK);
        ParticipationCodeAttempt locked = failTimes(Policy.PARTICIPATION_CODE_MAX_FAILURES);
        assertThat(locked.isLockExpired(later.minusNanos(1000))).isFalse();
        assertThat(locked.isLockExpired(later)).isTrue();

        ParticipationCodeAttempt attempt = locked.fail(later);

        assertThat(attempt).isEqualTo(new ParticipationCodeAttempt(1, null));
        assertThat(attempt.isLocked(later)).isFalse();
    }

    @Test
    void 새_시도도_정책_횟수째에_다시_잠근다() {
        Instant later = NOW.plus(Policy.PARTICIPATION_CODE_LOCK);
        ParticipationCodeAttempt attempt = failTimes(Policy.PARTICIPATION_CODE_MAX_FAILURES);
        for (int i = 1; i < Policy.PARTICIPATION_CODE_MAX_FAILURES; i++) {
            attempt = attempt.fail(later);
            assertThat(attempt.failureCount()).isEqualTo(i);
            assertThat(attempt.isLocked(later)).isFalse();
        }

        attempt = attempt.fail(later);

        assertThat(attempt.failureCount()).isEqualTo(Policy.PARTICIPATION_CODE_MAX_FAILURES);
        assertThat(attempt.lockedUntil()).isEqualTo(later.plus(Policy.PARTICIPATION_CODE_LOCK));
    }

    private static ParticipationCodeAttempt failTimes(int times) {
        ParticipationCodeAttempt attempt = ParticipationCodeAttempt.NONE;
        for (int i = 0; i < times; i++) {
            attempt = attempt.fail(NOW);
        }
        return attempt;
    }
}
