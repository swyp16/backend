package kr.moadream.member.application.service;

import java.time.Clock;
import java.time.Instant;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.member.application.port.inbound.MemberWithdrawnEvent;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import kr.moadream.member.application.port.outbound.LoadMemberPort;
import kr.moadream.member.application.port.outbound.SaveMemberPort;
import kr.moadream.member.domain.Member;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class WithdrawMemberService implements WithdrawMemberUseCase {

    private final LoadMemberPort loadMember;
    private final SaveMemberPort saveMember;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    WithdrawMemberService(LoadMemberPort loadMember, SaveMemberPort saveMember, ApplicationEventPublisher events,
            Clock clock) {
        this.loadMember = loadMember;
        this.saveMember = saveMember;
        this.events = events;
        this.clock = clock;
    }

    @Override
    public void withdraw(String memberId) {
        Member member = loadMember.findByIdForUpdate(memberId).orElseThrow(MemberNotFoundException::new);
        if (member.isWithdrawn()) {
            return;
        }
        saveMember.saveWithdrawal(member.withdraw(Instant.now(clock)));
        events.publishEvent(new MemberWithdrawnEvent(memberId));
    }
}
