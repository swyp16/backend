package kr.moadream.funding.application.service;

import java.time.Clock;
import java.time.Instant;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.application.port.inbound.FundingParticipationException;
import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase;
import kr.moadream.funding.application.port.inbound.RequireFundingViewAccessQuery;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort.Notice;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort.Target;
import kr.moadream.funding.domain.FundingProgress;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.member.application.port.inbound.GetMemberQuery;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FundingParticipationService implements FundingParticipationUseCase {

    private final FundingParticipationPort participations;
    private final RequireFundingViewAccessQuery access;
    private final LockMemberUseCase members;
    private final GetMemberQuery profiles;
    private final FundingProgressCalculator progress;
    private final Clock clock;

    FundingParticipationService(FundingParticipationPort participations, RequireFundingViewAccessQuery access,
            LockMemberUseCase members, GetMemberQuery profiles, FundingProgressCalculator progress, Clock clock) {
        this.participations = participations;
        this.access = access;
        this.members = members;
        this.profiles = profiles;
        this.progress = progress;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public AmountLimit amountLimit(String memberId, String fundingId) {
        profiles.getMe(memberId);
        requireParticipantAccess(memberId, fundingId);
        Target funding = participations.findFunding(fundingId).orElseThrow(NotFoundException::new);
        FundingProgress current = progressOf(fundingId, funding, Instant.now(clock));
        requireOpen(current);
        return new AmountLimit(fundingId, funding.recipientName(), current.availableAmount());
    }

    @Override
    @Transactional
    public TransferGuide transferGuide(String memberId, String fundingId, long amount) {
        Target funding = lockForParticipation(memberId, fundingId);
        Instant now = Instant.now(clock);
        requireBeforeDeadline(funding, now);
        requireOpenAndWithinLimit(progressOf(fundingId, funding, now), amount);
        return participations.transferGuide(fundingId, amount);
    }

    @Override
    @Transactional
    public Receipt notifyTransfer(String memberId, String fundingId, long amount, String message) {
        Target funding = lockForParticipation(memberId, fundingId);
        participations.findNotice(fundingId, memberId).ifPresent(FundingParticipationService::rejectRenotification);
        Instant now = Instant.now(clock);
        requireBeforeDeadline(funding, now);
        requireOpenAndWithinLimit(progressOf(fundingId, funding, now), amount);
        Notice saved = participations.saveNotice(fundingId, memberId, amount, message, now);
        return new Receipt(saved.id(), profiles.displayName(funding.ownerId()), saved.notifiedAmount(), saved.status(),
                saved.notifiedAt(), saved.messageWritten());
    }

    private Target lockForParticipation(String memberId, String fundingId) {
        if (!members.lockActive(memberId)) {
            throw new MemberNotFoundException();
        }
        Target funding = participations.lockFunding(fundingId).orElseThrow(NotFoundException::new);
        requireParticipantAccess(memberId, fundingId);
        return funding;
    }

    private void requireParticipantAccess(String memberId, String fundingId) {
        if (access.requireViewAccess(memberId, fundingId) == FundingRole.OWNER) {
            throw FundingParticipationException.ownFunding();
        }
    }

    private FundingProgress progressOf(String fundingId, Target funding, Instant now) {
        return progress.calculateAt(funding.storedStatus(), funding.goalAmount(), funding.deadlineAt(),
                participations.findAll(fundingId), now);
    }

    private static void requireBeforeDeadline(Target funding, Instant now) {
        if (!now.isBefore(funding.deadlineAt())) {
            throw FundingParticipationException.closed();
        }
    }

    private static void requireOpen(FundingProgress current) {
        if (current.status() != FundingStatus.IN_PROGRESS) {
            throw FundingParticipationException.closed();
        }
    }

    private static void requireOpenAndWithinLimit(FundingProgress current, long amount) {
        if (current.status() == FundingStatus.PARTICIPATION_CLOSED
                || (current.status() == FundingStatus.IN_PROGRESS && amount > current.availableAmount())) {
            throw FundingParticipationException.exceedsLimit(current.availableAmount());
        }
        requireOpen(current);
    }

    private static void rejectRenotification(Notice notice) {
        switch (notice.status()) {
            case PENDING, CONFIRMED -> throw FundingParticipationException.alreadyNotified(notice.id(),
                    notice.notifiedAt(), notice.notifiedAmount(), notice.status());
            case UNPAID -> throw FundingParticipationException.renotificationNotAllowed();
            case MESSAGE_ONLY -> { }
        }
    }
}
