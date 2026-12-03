package kr.moadream.auth.application.port.out;

import java.time.Instant;

public interface AccessTokenPort {

    String issue(String memberId, Instant issuedAt, Instant expiresAt);
}
