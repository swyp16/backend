package kr.moadream.auth.application.service;

import kr.moadream.auth.application.port.outbound.RefreshTokenPort;
import kr.moadream.member.application.port.inbound.MemberWithdrawnEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 탈퇴한 회원의 로그인을 모두 끊는다. 탈퇴와 같은 트랜잭션에서 돈다. */
@Component
class MemberWithdrawnListener {

    private final RefreshTokenPort refreshTokens;

    MemberWithdrawnListener(RefreshTokenPort refreshTokens) {
        this.refreshTokens = refreshTokens;
    }

    @EventListener
    void endSessions(MemberWithdrawnEvent event) {
        refreshTokens.deleteAllOfMember(event.memberId());
    }
}
