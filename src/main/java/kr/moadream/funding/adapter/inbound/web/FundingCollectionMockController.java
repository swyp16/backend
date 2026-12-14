package kr.moadream.funding.adapter.inbound.web;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import kr.moadream.common.CommonConfig;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.Policy;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.adapter.inbound.web.FundingCollectionMockData.Funding;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 진행 중 펀딩의 마감일은 오늘(KST)에서 며칠 뒤이고, 끝난 펀딩은 고정된 과거 날짜다. */
@RestController
@Profile("mock")
class FundingCollectionMockController implements FundingCollectionApi {

    private final Clock clock;

    FundingCollectionMockController(Clock clock) {
        this.clock = clock;
    }

    @Override
    public FundingCollectionResponse get(String memberId, String fundingId) {
        Funding funding = find(fundingId);
        long confirmedAmount = sum(funding, DepositStatus.CONFIRMED);
        long shortfallAmount = Math.max(0, funding.goalAmount() - confirmedAmount);
        boolean inProgress = funding.status() == FundingStatus.IN_PROGRESS;
        LocalDate endDate = inProgress
                ? LocalDate.now(clock.withZone(CommonConfig.KST)).plusDays(funding.daysToEnd()) : funding.endDate();
        // mock 은 개설일을 모르므로 최대 기간은 보지 않고 횟수만 본다.
        boolean extendable = inProgress && funding.remainingExtensionCount() > 0;
        boolean deadlineBannerVisible = extendable && funding.daysToEnd() <= Policy.FUNDING_DEADLINE_SOON_DAYS
                && shortfallAmount > 0;
        return new FundingCollectionResponse(funding.id(), funding.title(), funding.status(), endDate,
                funding.status().isFinal() ? null : funding.daysToEnd(), funding.goalAmount(), confirmedAmount,
                confirmedAmount * 100 / funding.goalAmount(), shortfallAmount,
                count(funding, DepositStatus.PENDING), sum(funding, DepositStatus.PENDING),
                count(funding, DepositStatus.CONFIRMED),
                funding.participations().size(), funding.remainingExtensionCount(), extendable, deadlineBannerVisible,
                "/f/" + funding.id(), funding.participationCode());
    }

    @Override
    public PageResponse<CollectionParticipationResponse> listParticipations(String memberId, String fundingId,
            CollectionTab tab, PageQuery query) {
        List<CollectionParticipationResponse> all = find(fundingId).participations().stream()
                .filter(row -> switch (tab) {
                    case PENDING -> row.depositStatus() == DepositStatus.PENDING;
                    case CONFIRMED -> row.depositStatus() == DepositStatus.CONFIRMED;
                    case ALL -> true;
                })
                // 안정 정렬이라 묶음 안에서는 고정 데이터의 순서(송금 알림 시각 내림차순)가 그대로 남는다.
                .sorted(Comparator.comparingInt(row -> group(row.depositStatus())))
                .toList();
        return PageResponse.of(all.stream().skip(query.offset()).limit(query.size()).toList(), query, all.size());
    }

    private static Funding find(String fundingId) {
        Funding funding = FundingCollectionMockData.FUNDINGS.get(fundingId);
        if (funding == null) {
            throw new NotFoundException();
        }
        return funding;
    }

    private static int group(DepositStatus status) {
        return switch (status) {
            case PENDING -> 0;
            case CONFIRMED, UNPAID -> 1;
            case MESSAGE_ONLY -> 2;
        };
    }

    private static long sum(Funding funding, DepositStatus status) {
        return funding.participations().stream().filter(row -> row.depositStatus() == status)
                .mapToLong(CollectionParticipationResponse::notifiedAmount).sum();
    }

    private static long count(Funding funding, DepositStatus status) {
        return funding.participations().stream().filter(row -> row.depositStatus() == status).count();
    }
}
