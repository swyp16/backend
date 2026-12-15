package kr.moadream.funding.application.service;

import kr.moadream.funding.application.port.outbound.FundingAccessPort;
import kr.moadream.funding.application.port.outbound.ParticipationCodeAttemptPort;
import kr.moadream.member.application.port.inbound.MemberWithdrawnEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** 탈퇴와 같은 트랜잭션에서 참여코드 오입력 기록과 열람 권한을 지운다. */
@Component
class ParticipationCodeWithdrawalListener {

    private final ParticipationCodeAttemptPort attempts;
    private final FundingAccessPort accesses;

    ParticipationCodeWithdrawalListener(ParticipationCodeAttemptPort attempts, FundingAccessPort accesses) {
        this.attempts = attempts;
        this.accesses = accesses;
    }

    @EventListener
    void deleteEntryRecords(MemberWithdrawnEvent event) {
        attempts.deleteAllOfMember(event.memberId());
        accesses.deleteAllOfMember(event.memberId());
    }
}
