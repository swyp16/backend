package kr.moadream.auth.application.port.outbound;

import java.time.Instant;

public interface AccessTokenPort {

    String issue(String memberId, Instant issuedAt, Instant expiresAt);
}
