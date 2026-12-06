package kr.moadream.auth.application.port.inbound;

import java.time.Duration;

public interface SessionUseCase {

    Duration ACCESS_TTL = Duration.ofMinutes(15);
    Duration REFRESH_TTL = Duration.ofDays(14);
    Duration REFRESH_REUSE_GRACE = Duration.ofSeconds(30);

    TokenPair refresh(String refreshToken);

    void logout(String refreshToken);
}
