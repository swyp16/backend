package kr.moadream.funding.application.service;

import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.CONFIRMED;
import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.MESSAGE_ONLY;
import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.PENDING;
import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.UNPAID;
import static kr.moadream.funding.domain.FundingStatus.ACHIEVED;
import static kr.moadream.funding.domain.FundingStatus.FAILED;
import static kr.moadream.funding.domain.FundingStatus.IN_PROGRESS;
import static kr.moadream.funding.domain.FundingStatus.PARTICIPATION_CLOSED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import kr.moadream.funding.domain.FundingParticipation;
import kr.moadream.funding.domain.FundingProgress;
import kr.moadream.funding.domain.FundingStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FundingProgressCalculatorTest {

    private static final long GOAL_AMOUNT = 189_000;
    private static final LocalDate END_DATE = LocalDate.of(2026, 12, 20);
    private static final Instant DEADLINE = Instant.parse("2026-12-20T15:00:00Z");
    private static final Instant BEFORE_DEADLINE = DEADLINE.minusNanos(1_000);
    private static final FundingParticipation CONFIRMED_87K = new FundingParticipation("A", 87_000, CONFIRMED);
    private static final FundingParticipation CONFIRMED_144K = new FundingParticipation("A", 144_000, CONFIRMED);
    private static final FundingParticipation PENDING_45K = new FundingParticipation("B", 45_000, PENDING);
    private static final FundingParticipation CONFIRMED_45K = new FundingParticipation("B", 45_000, CONFIRMED);
    private static final FundingParticipation UNPAID_45K = new FundingParticipation("B", 45_000, UNPAID);

    @Test
    void e01UsesConfirmedAmountForProgressAndReservesPendingAmount() {
        FundingProgress progress = calculator(BEFORE_DEADLINE).calculate(IN_PROGRESS, GOAL_AMOUNT, DEADLINE,
                List.of(CONFIRMED_87K, PENDING_45K, new FundingParticipation("C", 90_000, UNPAID),
                        new FundingParticipation("D", 0, MESSAGE_ONLY)));

        assertThat(progress).isEqualTo(new FundingProgress(IN_PROGRESS, 87_000, 46, 57_000, 102_000, 2, 45_000));
    }

    @Test
    void confirmedAmountJustBelowGoalDisplays99PercentAndStaysInProgress() {
        FundingProgress progress = calculator(BEFORE_DEADLINE).calculate(IN_PROGRESS, GOAL_AMOUNT, DEADLINE,
                List.of(new FundingParticipation("A", 188_500, CONFIRMED)));

        assertThat(progress).isEqualTo(new FundingProgress(IN_PROGRESS, 188_500, 99, 500, 500, 1, 0));
    }

    @Test
    void e01A2ClosesParticipationWhenPendingAmountCoversShortfall() {
        FundingProgress progress = calculator(BEFORE_DEADLINE).calculate(IN_PROGRESS, GOAL_AMOUNT, DEADLINE,
                List.of(CONFIRMED_144K, PENDING_45K));

        assertThat(progress).isEqualTo(new FundingProgress(PARTICIPATION_CLOSED, 144_000, 76, 0, 45_000, 2, 45_000));
    }

    @Test
    void deadlineStartsAtMidnightKstAfterEndDate() {
        assertThat(FundingProgressCalculator.deadlineAt(END_DATE)).isEqualTo(DEADLINE);
        var participations = List.of(CONFIRMED_87K, PENDING_45K);

        assertThat(calculator(BEFORE_DEADLINE).calculate(IN_PROGRESS, GOAL_AMOUNT, DEADLINE, participations).status())
                .isEqualTo(IN_PROGRESS);
        assertThat(calculator(DEADLINE).calculate(IN_PROGRESS, GOAL_AMOUNT, DEADLINE, participations))
                .isEqualTo(new FundingProgress(FAILED, 87_000, 46, 57_000, 102_000, 2, 45_000));
        assertThat(calculator(DEADLINE).calculate(IN_PROGRESS, GOAL_AMOUNT, DEADLINE, List.of()).status())
                .isEqualTo(FAILED);
    }

    @Test
    void rejectingPendingDepositBeforeDeadlineReopensParticipation() {
        FundingProgress progress = calculator(BEFORE_DEADLINE).calculateAfterDepositChange(
                PARTICIPATION_CLOSED, GOAL_AMOUNT, DEADLINE, List.of(CONFIRMED_144K, PENDING_45K),
                List.of(CONFIRMED_144K, UNPAID_45K));

        assertThat(progress).isEqualTo(new FundingProgress(IN_PROGRESS, 144_000, 76, 45_000, 45_000, 1, 0));
    }

    @Test
    void confirmingPendingDepositAfterDeadlineCanAchieveGoal() {
        FundingProgressCalculator calculator = calculator(DEADLINE.plusSeconds(1));
        var beforeChange = List.of(CONFIRMED_144K, PENDING_45K);
        assertThat(calculator.calculate(IN_PROGRESS, GOAL_AMOUNT, DEADLINE, beforeChange).status())
                .isEqualTo(PARTICIPATION_CLOSED);

        FundingProgress progress = calculator.calculateAfterDepositChange(IN_PROGRESS, GOAL_AMOUNT, DEADLINE,
                beforeChange, List.of(CONFIRMED_144K, CONFIRMED_45K));

        assertThat(progress).isEqualTo(new FundingProgress(ACHIEVED, 189_000, 100, 0, 0, 2, 0));
    }

    @Test
    void rejectingPendingDepositAfterDeadlineCausesFailure() {
        FundingProgress progress = calculator(DEADLINE.plusSeconds(1)).calculateAfterDepositChange(
                PARTICIPATION_CLOSED, GOAL_AMOUNT, DEADLINE, List.of(CONFIRMED_144K, PENDING_45K),
                List.of(CONFIRMED_144K, UNPAID_45K));

        assertThat(progress).isEqualTo(new FundingProgress(FAILED, 144_000, 76, 45_000, 45_000, 1, 0));
    }

    @Test
    void confirmingPendingDepositAfterDeadlineUpdatesAmountOfFailedFunding() {
        FundingProgress progress = calculator(DEADLINE.plusSeconds(1)).calculateAfterDepositChange(
                IN_PROGRESS, GOAL_AMOUNT, DEADLINE, List.of(CONFIRMED_87K, PENDING_45K),
                List.of(CONFIRMED_87K, CONFIRMED_45K));

        assertThat(progress).isEqualTo(new FundingProgress(FAILED, 132_000, 69, 57_000, 57_000, 2, 0));
    }

    @Test
    void depositChangeUsesOneClockReadingAcrossDeadline() {
        Clock clock = mock(Clock.class);
        when(clock.instant()).thenReturn(BEFORE_DEADLINE, DEADLINE);
        FundingProgress progress = new FundingProgressCalculator(clock).calculateAfterDepositChange(
                PARTICIPATION_CLOSED, GOAL_AMOUNT, DEADLINE, List.of(CONFIRMED_144K, PENDING_45K),
                List.of(CONFIRMED_144K, UNPAID_45K));

        assertThat(progress.status()).isEqualTo(IN_PROGRESS);
        verify(clock).instant();
    }

    @Test
    void firstDepositChangeAtDeadlinePreservesFailureEvenIfReconfirmationExceedsGoal() {
        FundingProgress progress = calculator(DEADLINE).calculateAfterDepositChange(IN_PROGRESS, GOAL_AMOUNT, DEADLINE,
                List.of(CONFIRMED_144K, new FundingParticipation("B", 66_000, UNPAID)),
                List.of(CONFIRMED_144K, new FundingParticipation("B", 66_000, CONFIRMED)));

        assertThat(progress).isEqualTo(new FundingProgress(FAILED, 210_000, 111, 0, 0, 2, 0));
    }

    @ParameterizedTest
    @EnumSource(value = FundingStatus.class, names = {"ACHIEVED", "FAILED", "CANCELED"})
    void existingFinalStatusStaysWhileReconfirmationUpdatesProgress(FundingStatus status) {
        var extraUnpaid = new FundingParticipation("A", 21_000, UNPAID);
        var extraConfirmed = new FundingParticipation("A", 21_000, CONFIRMED);
        FundingProgress progress = calculator(DEADLINE.plusSeconds(1)).calculateAfterDepositChange(
                status, GOAL_AMOUNT, DEADLINE, List.of(CONFIRMED_144K, CONFIRMED_45K, extraUnpaid),
                List.of(CONFIRMED_144K, CONFIRMED_45K, extraConfirmed));

        assertThat(progress).isEqualTo(new FundingProgress(status, 210_000, 111, 0, 0, 2, 0));
    }

    @Test
    void achievedStatusStaysEvenIfConfirmedAmountIsBelowGoal() {
        FundingProgress progress = calculator(DEADLINE).calculate(ACHIEVED, GOAL_AMOUNT, DEADLINE,
                List.of(CONFIRMED_144K));

        assertThat(progress).isEqualTo(new FundingProgress(ACHIEVED, 144_000, 76, 45_000, 45_000, 1, 0));
    }

    private static FundingProgressCalculator calculator(Instant now) {
        return new FundingProgressCalculator(Clock.fixed(now, ZoneOffset.UTC));
    }
}
