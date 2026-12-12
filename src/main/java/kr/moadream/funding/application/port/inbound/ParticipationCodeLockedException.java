package kr.moadream.funding.application.port.inbound;

import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/** 오입력이 쌓여 참여코드 입력이 잠겼다(A04-L). remainingSeconds 는 남은 잠금 시간(초, 올림)이다. */
public class ParticipationCodeLockedException extends ErrorResponseException {

    private final long remainingSeconds;

    public ParticipationCodeLockedException(Duration remaining) {
        super(HttpStatus.TOO_MANY_REQUESTS);
        long seconds = remaining.getSeconds() + (remaining.getNano() > 0 ? 1 : 0);
        this.remainingSeconds = Math.max(1, seconds);
        getBody().setDetail("참여코드를 여러 번 잘못 입력했습니다. 잠시 후 다시 시도해 주세요.");
        getBody().setProperty("code", "PARTICIPATION_CODE_LOCKED");
        getBody().setProperty("remainingSeconds", remainingSeconds);
        getHeaders().set("Retry-After", Long.toString(remainingSeconds));
    }

    public long remainingSeconds() {
        return remainingSeconds;
    }
}
