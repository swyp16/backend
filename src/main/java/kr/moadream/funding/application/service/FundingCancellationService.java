package kr.moadream.funding.application.service;

import java.time.Clock;
import java.time.Instant;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.application.port.inbound.CancelFundingUseCase;
import kr.moadream.funding.application.port.inbound.FundingCancelNotAllowedException;
import kr.moadream.funding.application.port.outbound.FundingCancellationPort;
import kr.moadream.funding.application.port.outbound.FundingCancellationPort.Target;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FundingCancellationService implements CancelFundingUseCase {

    private final FundingCancellationPort fundings;
    private final FundingParticipationPort participations;
    private final LockMemberUseCase lockMember;
    private final FundingProgressCalculator progress;
    private final Clock clock;

    FundingCancellationService(FundingCancellationPort fundings, LockMemberUseCase lockMember,
            FundingProgressCalculator progress, Clock clock, FundingParticipationPort participations) {
        this.fundings = fundings;
        this.lockMember = lockMember;
        this.progress = progress;
        this.participations = participations;
        this.clock = clock;
    }

    /**
     * 펀딩 행을 잠가 연타와 동시 요청을 한 줄로 세운다. 먼저 온 요청만 취소하고 나머지는 그 결과를 돌려준다.
     * 개설자 확인을 상태 확인보다 먼저 해서, 다른 회원에게는 펀딩이 있는지도 알리지 않는다.
     * 탈퇴한 회원은 남은 access token 으로도 취소하지 못하게 회원 행을 먼저 잠그고 활동 중인지 본다.
     */
    @Override
    @Transactional
    public Result cancel(String memberId, String fundingId) {
        if (!lockMember.lockActive(memberId)) {
            throw new MemberNotFoundException();
        }
        Target funding = fundings.lock(fundingId)
                .filter(target -> target.ownerId().equals(memberId))
                .orElseThrow(NotFoundException::new);
        if (funding.storedStatus() == FundingStatus.CANCELED) {
            return new Result(fundingId, funding.canceledAt());
        }
        Instant now = Instant.now(clock);
        if (!now.isBefore(funding.deadlineAt())) {
            throw new FundingCancelNotAllowedException();
        }
        FundingStatus status = progress.calculateAt(funding.storedStatus(), funding.goalAmount(),
                funding.deadlineAt(), participations.findAll(fundingId), now).status();
        if (status.isFinal()) {
            throw new FundingCancelNotAllowedException();
        }
        fundings.cancel(fundingId, now);
        return new Result(fundingId, now);
    }
}
