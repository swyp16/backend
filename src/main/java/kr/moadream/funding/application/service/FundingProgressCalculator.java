package kr.moadream.funding.application.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import kr.moadream.common.CommonConfig;
import kr.moadream.funding.domain.FundingParticipation;
import kr.moadream.funding.domain.FundingProgress;
import kr.moadream.funding.domain.FundingStatus;
import org.springframework.stereotype.Service;

@Service
public class FundingProgressCalculator {

    private final Clock clock;

    public FundingProgressCalculator(Clock clock) {
        this.clock = clock;
    }

    public static Instant deadlineAt(LocalDate endDate) {
        return endDate.plusDays(1).atStartOfDay(CommonConfig.KST).toInstant();
    }

    public FundingProgress calculate(
            FundingStatus currentStatus, long goalAmount, Instant deadlineAt,
            Collection<FundingParticipation> participations) {
        return calculateAt(currentStatus, goalAmount, deadlineAt, participations, Instant.now(clock));
    }

    FundingProgress calculateAt(FundingStatus currentStatus, long goalAmount, Instant deadlineAt,
            Collection<FundingParticipation> participations, Instant now) {
        return calculate(currentStatus, goalAmount, participations, !now.isBefore(deadlineAt));
    }

    /**
     * 입금 상태 변경을 저장하는 트랜잭션에서 변경 직전과 변경 직후의 참여 내역을 전달한다.
     * 변경 직전 합계에서 이미 성립한 최종 상태를 확정하고, 같은 기준 시각으로 변경 후 금액과 상태를 계산한다.
     */
    public FundingProgress calculateAfterDepositChange(
            FundingStatus currentStatus, long goalAmount, Instant deadlineAt,
            Collection<FundingParticipation> beforeChange, Collection<FundingParticipation> afterChange) {
        boolean deadlineReached = !Instant.now(clock).isBefore(deadlineAt);
        FundingStatus statusBeforeChange =
                calculate(currentStatus, goalAmount, beforeChange, deadlineReached).status();
        return calculate(statusBeforeChange, goalAmount, afterChange, deadlineReached);
    }

    private static FundingProgress calculate(
            FundingStatus currentStatus, long goalAmount,
            Collection<FundingParticipation> participations, boolean deadlineReached) {
        if (goalAmount <= 0) {
            throw new IllegalArgumentException("Funding goal must be positive");
        }

        long confirmedAmount = 0;
        long pendingAmount = 0;
        Set<String> participantIds = new HashSet<>();
        for (FundingParticipation participation : participations) {
            switch (participation.depositStatus()) {
                case CONFIRMED -> {
                    confirmedAmount = Math.addExact(confirmedAmount, participation.amount());
                    participantIds.add(participation.participantId());
                }
                case PENDING -> {
                    pendingAmount = Math.addExact(pendingAmount, participation.amount());
                    participantIds.add(participation.participantId());
                }
                case UNPAID, MESSAGE_ONLY -> { }
            }
        }

        long shortfallAmount = Math.max(0, goalAmount - confirmedAmount);
        long availableAmount = Math.max(0, shortfallAmount - pendingAmount);
        long achievementRate = BigDecimal.valueOf(confirmedAmount).movePointRight(2)
                .divide(BigDecimal.valueOf(goalAmount), 0, RoundingMode.FLOOR).longValueExact();
        FundingStatus status = resolveStatus(currentStatus, shortfallAmount, availableAmount, deadlineReached);
        return new FundingProgress(status, confirmedAmount, achievementRate, availableAmount, shortfallAmount,
                participantIds.size());
    }

    private static FundingStatus resolveStatus(
            FundingStatus currentStatus, long shortfallAmount, long availableAmount, boolean deadlineReached) {
        if (currentStatus.isFinal()) {
            return currentStatus;
        }
        if (shortfallAmount == 0) {
            return FundingStatus.ACHIEVED;
        }
        if (availableAmount == 0) {
            return FundingStatus.PARTICIPATION_CLOSED;
        }
        return deadlineReached ? FundingStatus.FAILED : FundingStatus.IN_PROGRESS;
    }
}
