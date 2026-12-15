package kr.moadream.funding.application.service;

import java.time.LocalDate;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.ExtendFundingUseCase;
import kr.moadream.funding.application.port.inbound.FundingExtensionException;
import kr.moadream.funding.application.port.outbound.FundingExtensionPort;
import kr.moadream.funding.application.port.outbound.FundingExtensionPort.Target;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FundingExtensionService implements ExtendFundingUseCase {

    private final FundingExtensionPort fundings;
    private final FundingParticipationPort participations;
    private final LockMemberUseCase lockMember;
    private final FundingProgressCalculator progress;

    FundingExtensionService(FundingExtensionPort fundings, LockMemberUseCase lockMember,
            FundingProgressCalculator progress, FundingParticipationPort participations) {
        this.fundings = fundings;
        this.lockMember = lockMember;
        this.progress = progress;
        this.participations = participations;
    }

    /**
     * 펀딩 행을 잠가 연타와 동시 요청을 한 줄로 세운다. 요청이 보낸 마감일이 저장된 마감일과 같을 때만 늘리므로,
     * 같은 화면에서 여러 번 보내도 한 번만 늘어난다. 뒤에 온 요청은 먼저 처리된 결과를 받는다.
     * 같은 결과를 돌려주는 것은 직전 연장까지다. 그 뒤에 또 연장했으면 옛 마감일 요청은 409다.
     * 개설자 확인을 상태 확인보다 먼저 해서, 다른 회원에게는 펀딩이 있는지도 알리지 않는다.
     * 연장한 마감일도 개설한 날(KST)부터 최대 기간(Policy.FUNDING_MAX_PERIOD) 안이어야 한다.
     * 탈퇴한 회원은 남은 access token 으로도 연장하지 못하게 회원 행을 먼저 잠그고 활동 중인지 본다.
     */
    @Override
    @Transactional
    public Result extend(String memberId, String fundingId, LocalDate currentEndDate) {
        if (!lockMember.lockActive(memberId)) {
            throw new MemberNotFoundException();
        }
        Target funding = fundings.lock(fundingId)
                .filter(target -> target.ownerId().equals(memberId))
                .orElseThrow(NotFoundException::new);
        // 요청이 보낸 날짜에 더하지 않고 저장된 마감일에서 뺀다. 범위를 벗어난 날짜를 보내도 넘치지 않는다.
        if (funding.extensionCount() > 0
                && funding.endDate().minus(Policy.FUNDING_EXTENSION_PERIOD).equals(currentEndDate)) {
            return new Result(fundingId, currentEndDate, funding.endDate(), remaining(funding.extensionCount()));
        }
        FundingStatus status = progress.calculate(funding.storedStatus(), funding.goalAmount(),
                funding.deadlineAt(), participations.findAll(fundingId)).status();
        if (status != FundingStatus.IN_PROGRESS || !funding.endDate().equals(currentEndDate)) {
            throw FundingExtensionException.notAllowed();
        }
        if (funding.extensionCount() >= Policy.FUNDING_EXTENSION_MAX_COUNT) {
            throw FundingExtensionException.limitExceeded();
        }
        LocalDate extended = funding.endDate().plus(Policy.FUNDING_EXTENSION_PERIOD);
        if (extended.isAfter(funding.openedDate().plus(Policy.FUNDING_MAX_PERIOD))) {
            throw FundingExtensionException.periodExceeded();
        }
        fundings.extend(fundingId, extended, FundingProgressCalculator.deadlineAt(extended));
        return new Result(fundingId, currentEndDate, extended, remaining(funding.extensionCount() + 1));
    }

    private static int remaining(int extensionCount) {
        return Policy.FUNDING_EXTENSION_MAX_COUNT - extensionCount;
    }
}
