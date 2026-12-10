package kr.moadream.terms.application.port.inbound;

import java.time.Instant;

public interface AgreeTermsUseCase {

    /**
     * 가입 트랜잭션 안에서 부른다. 동의받는 약관의 지금 버전마다 동의 기록을 남긴다.
     * 동의받을 약관의 지금 버전이 없으면 {@link TermsNotReadyException}.
     */
    void agreeRequired(String memberId, Instant agreedAt);
}
