package kr.moadream.funding.application.service;

import kr.moadream.funding.application.port.outbound.ParticipationCodeAttemptPort;
import kr.moadream.member.application.port.inbound.MemberWithdrawnEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 탈퇴한 회원의 참여코드 오입력 기록을 지운다. 탈퇴와 같은 트랜잭션에서 돈다. */
@Component
class ParticipationCodeWithdrawalListener {

    private final ParticipationCodeAttemptPort attempts;

    ParticipationCodeWithdrawalListener(ParticipationCodeAttemptPort attempts) {
        this.attempts = attempts;
    }

    @EventListener
    void deleteAttempts(MemberWithdrawnEvent event) {
        attempts.deleteAllOfMember(event.memberId());
    }
}
