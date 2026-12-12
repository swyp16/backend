package kr.moadream.funding.domain;

import java.time.Duration;
import java.time.Instant;
import kr.moadream.common.Policy;

/**
 * 회원 한 명의 참여코드 오입력 상태. 맞히면 처음으로 돌아간다.
 * 오입력이 Policy.PARTICIPATION_CODE_MAX_FAILURES 번에 닿으면 Policy.PARTICIPATION_CODE_LOCK 동안 잠근다.
 * 잠금이 끝나면 횟수도 처음으로 돌아가, 다음 오입력은 새 시도의 1번째다.
 *
 * @param lockedUntil 이 시각부터 다시 입력할 수 있다. 잠그지 않았으면 null 이다.
 */
public record ParticipationCodeAttempt(int failureCount, Instant lockedUntil) {

    public static final ParticipationCodeAttempt NONE = new ParticipationCodeAttempt(0, null);

    public ParticipationCodeAttempt {
        if (failureCount < 0) {
            throw new IllegalArgumentException("failureCount must be non-negative");
        }
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** 잠겨 있으면 남은 시간, 아니면 0이다. */
    public Duration remainingLock(Instant now) {
        return isLocked(now) ? Duration.between(now, lockedUntil) : Duration.ZERO;
    }

    /** 잠금이 끝났는지. 끝난 잠금의 횟수는 다음 오입력에서 버린다. */
    public boolean isLockExpired(Instant now) {
        return lockedUntil != null && !now.isBefore(lockedUntil);
    }

    public ParticipationCodeAttempt fail(Instant now) {
        ParticipationCodeAttempt current = isLockExpired(now) ? NONE : this;
        int failures = Math.addExact(current.failureCount, 1);
        Instant until = failures >= Policy.PARTICIPATION_CODE_MAX_FAILURES
                ? now.plus(Policy.PARTICIPATION_CODE_LOCK)
                : current.lockedUntil;
        return new ParticipationCodeAttempt(failures, until);
    }
}
