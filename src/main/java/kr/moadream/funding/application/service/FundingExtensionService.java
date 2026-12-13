package kr.moadream.funding.application.service;

import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.ExtendFundingUseCase;
import kr.moadream.funding.application.port.inbound.FundingExtensionException;
import kr.moadream.funding.application.port.outbound.FundingExtensionPort;
import kr.moadream.funding.application.port.outbound.FundingExtensionPort.Target;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FundingExtensionService implements ExtendFundingUseCase {

    private final FundingExtensionPort fundings;
    private final LockMemberUseCase lockMember;
    private final FundingProgressCalculator progress;

    FundingExtensionService(FundingExtensionPort fundings, LockMemberUseCase lockMember,
            FundingProgressCalculator progress) {
        this.fundings = fundings;
        this.lockMember = lockMember;
        this.progress = progress;
    }

    /**
     * 펀딩 행을 잠가 연타와 동시 요청을 한 줄로 세운다. 요청이 보낸 마감일이 저장된 마감일과 같을 때만 늘리므로,
     * 같은 화면에서 여러 번 보내도 한 번만 늘어난다. 뒤에 온 요청은 먼저 처리된 결과를 받는다.
     * 개설자 확인을 상태 확인보다 먼저 해서, 다른 회원에게는 펀딩이 있는지도 알리지 않는다.
     * 최대 기간(6개월)은 개설할 때만 보고 연장에는 적용하지 않는다.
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
        LocalDate extended = currentEndDate.plus(Policy.FUNDING_EXTENSION_PERIOD);
        if (funding.extensionCount() > 0 && funding.endDate().equals(extended)) {
            return new Result(fundingId, currentEndDate, extended, remaining(funding.extensionCount()));
        }
        // 참여 테이블(14-65)이 생기면 참여 내역을 넘겨 참여 마감·달성까지 계산한다. 지금은 참여가 없어 마감만 판단한다.
        FundingStatus status = progress.calculate(funding.storedStatus(), funding.goalAmount(),
                funding.deadlineAt(), List.of()).status();
        if (status != FundingStatus.IN_PROGRESS || !funding.endDate().equals(currentEndDate)) {
            throw FundingExtensionException.notAllowed();
        }
        if (funding.extensionCount() >= Policy.FUNDING_EXTENSION_MAX_COUNT) {
            throw FundingExtensionException.limitExceeded();
        }
        fundings.extend(fundingId, extended, FundingProgressCalculator.deadlineAt(extended));
        return new Result(fundingId, currentEndDate, extended, remaining(funding.extensionCount() + 1));
    }

    private static int remaining(int extensionCount) {
        return Policy.FUNDING_EXTENSION_MAX_COUNT - extensionCount;
    }
}
