package kr.moadream.funding.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import kr.moadream.funding.application.port.inbound.CodeEntryView;
import kr.moadream.funding.application.port.inbound.EnterFundingLinkUseCase;
import kr.moadream.funding.application.port.inbound.LinkEntryView;
import kr.moadream.funding.application.port.inbound.ParticipationCodeInvalidException;
import kr.moadream.funding.application.port.inbound.ParticipationCodeLockedException;
import kr.moadream.funding.application.port.inbound.SubmitParticipationCodeUseCase;
import kr.moadream.funding.application.port.outbound.FundingAccessPort;
import kr.moadream.funding.application.port.outbound.FundingEntrySnapshot;
import kr.moadream.funding.application.port.outbound.LoadFundingEntryPort;
import kr.moadream.funding.application.port.outbound.ParticipationCodeAttemptPort;
import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.funding.domain.LinkEntryResult;
import kr.moadream.funding.domain.ParticipationCode;
import kr.moadream.funding.domain.ParticipationCodeAttempt;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import org.springframework.transaction.annotation.Transactional;

/**
 * 공유 링크와 참여코드로 펀딩에 들어온다(14-52).
 *
 * <p>14-58 펀딩 저장 구조가 들어오기 전이라 빈으로 등록하지 않는다. {@link LoadFundingEntryPort}와
 * {@link FundingAccessPort} 구현이 생기면 {@code @Service}를 붙이고 FundingEntryController 가 부르게 바꾼다.
 */
@Transactional
class FundingEntryService implements EnterFundingLinkUseCase, SubmitParticipationCodeUseCase {

    private final LoadFundingEntryPort fundings;
    private final FundingAccessPort accesses;
    private final ParticipationCodeAttemptPort attempts;
    private final LockMemberUseCase lockMember;
    private final FundingProgressCalculator progress;
    private final Clock clock;

    FundingEntryService(LoadFundingEntryPort fundings, FundingAccessPort accesses,
            ParticipationCodeAttemptPort attempts, LockMemberUseCase lockMember,
            FundingProgressCalculator progress, Clock clock) {
        this.fundings = fundings;
        this.accesses = accesses;
        this.attempts = attempts;
        this.lockMember = lockMember;
        this.progress = progress;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public LinkEntryView enter(String memberId, String fundingId) {
        Optional<FundingEntrySnapshot> found = fundings.findById(fundingId);
        if (found.isEmpty()) {
            return LinkEntryView.CODE_REQUIRED;
        }
        FundingEntrySnapshot funding = found.get();
        FundingRole role = roleOf(memberId, funding);
        if (role != FundingRole.OWNER && funding.type() == FundingType.SURPRISE
                && !accesses.hasAccess(memberId, funding.id())) {
            return LinkEntryView.CODE_REQUIRED;
        }
        FundingStatus status = statusOf(funding);
        return new LinkEntryView(funding.id(), LinkEntryResult.of(status), role, status);
    }

    /**
     * 회원 행을 잠가 같은 회원의 요청을 한 줄로 세운다. 동시에 틀려도 횟수가 빠지지 않는다.
     * 틀린 코드와 잠금은 예외로 알리지만 오입력 기록은 남겨야 하므로 롤백하지 않는다.
     */
    @Override
    @Transactional(noRollbackFor = {ParticipationCodeInvalidException.class, ParticipationCodeLockedException.class})
    public CodeEntryView submit(String memberId, String code, String linkFundingId) {
        if (!lockMember.lockActive(memberId)) {
            throw new MemberNotFoundException();
        }
        Instant now = Instant.now(clock);
        ParticipationCodeAttempt attempt = attempts.load(memberId);
        if (attempt.isLocked(now)) {
            throw new ParticipationCodeLockedException(attempt.remainingLock(now));
        }

        Optional<FundingEntrySnapshot> found = ParticipationCode.normalize(code)
                .flatMap(fundings::findByParticipationCode)
                .filter(funding -> linkFundingId == null || funding.id().equals(linkFundingId));
        if (found.isEmpty()) {
            ParticipationCodeAttempt failed = attempt.fail(now);
            attempts.save(memberId, failed);
            if (failed.isLocked(now)) {
                throw new ParticipationCodeLockedException(failed.remainingLock(now));
            }
            throw new ParticipationCodeInvalidException();
        }
        if (!attempt.equals(ParticipationCodeAttempt.NONE)) {
            attempts.save(memberId, ParticipationCodeAttempt.NONE);
        }

        FundingEntrySnapshot funding = found.get();
        FundingRole role = roleOf(memberId, funding);
        FundingStatus status = statusOf(funding);
        // 종료된 펀딩은 마감 안내(S-2)만 보여 주므로 권한을 새로 남기지 않는다.
        if (role != FundingRole.OWNER && funding.type() == FundingType.SURPRISE && !status.isFinal()) {
            accesses.grant(memberId, funding.id());
        }
        return new CodeEntryView(funding.id(), CodeEntryResult.of(status), role, status);
    }

    private static FundingRole roleOf(String memberId, FundingEntrySnapshot funding) {
        return funding.ownerId().equals(memberId) ? FundingRole.OWNER : FundingRole.GUEST;
    }

    private FundingStatus statusOf(FundingEntrySnapshot funding) {
        return progress.calculate(funding.storedStatus(), funding.goalAmount(),
                FundingProgressCalculator.deadlineAt(funding.endDate()), funding.participations()).status();
    }
}
