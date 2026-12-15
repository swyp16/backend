package kr.moadream.funding.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kr.moadream.common.CommonConfig;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery;
import kr.moadream.funding.application.port.inbound.RequireFundingViewAccessQuery;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort.OwnParticipation;
import kr.moadream.funding.application.port.outbound.LoadFundingDetailPort;
import kr.moadream.funding.application.port.outbound.LoadFundingDetailPort.Funding;
import kr.moadream.funding.application.port.outbound.LoadFundingDetailPort.Item;
import kr.moadream.funding.domain.FundingParticipation;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingProgress;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.image.application.port.inbound.GetImageUrlQuery;
import kr.moadream.member.application.port.inbound.GetMemberQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class FundingDetailService implements GetFundingDetailQuery {

    private final RequireFundingViewAccessQuery access;
    private final LoadFundingDetailPort fundings;
    private final FundingParticipationPort participations;
    private final FundingProgressCalculator calculator;
    private final GetMemberQuery members;
    private final GetImageUrlQuery images;
    private final Clock clock;

    FundingDetailService(RequireFundingViewAccessQuery access, LoadFundingDetailPort fundings,
            FundingParticipationPort participations, FundingProgressCalculator calculator, GetMemberQuery members,
            GetImageUrlQuery images, Clock clock) {
        this.access = access;
        this.fundings = fundings;
        this.participations = participations;
        this.calculator = calculator;
        this.members = members;
        this.images = images;
        this.clock = clock;
    }

    /** 본인 참여와 같은 펀딩의 집계를 한 PostgreSQL 스냅샷에서 읽는다. */
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Detail get(String memberId, String fundingId) {
        FundingRole role = access.requireViewAccess(memberId, fundingId);
        Funding funding = fundings.findFunding(fundingId).orElseThrow(NotFoundException::new);
        List<Product> items = fundings.findItems(fundingId).stream().map(this::product).toList();
        List<FundingParticipation> rows = participations.findAll(fundingId);
        MyParticipation mine = participations.findOwnParticipation(fundingId, memberId)
                .map(FundingDetailService::myParticipation).orElse(null);
        Instant now = Instant.now(clock);
        FundingProgress progress = calculator.calculateAt(funding.storedStatus(), funding.goalAmount(),
                funding.deadlineAt(), rows, now);
        List<String> previewIds = rows.stream()
                .filter(FundingParticipation::countsAsParticipant)
                .map(FundingParticipation::participantId)
                .distinct()
                .limit(Policy.FUNDING_PARTICIPANT_PREVIEW_LIMIT)
                .toList();
        Set<String> memberIds = new HashSet<>(previewIds);
        memberIds.add(funding.ownerId());
        Map<String, String> names = members.displayNames(memberIds);
        List<String> preview = previewIds.stream().map(names::get).toList();
        long daysLeft = Math.max(0, ChronoUnit.DAYS.between(now.atZone(CommonConfig.KST).toLocalDate(), funding.endDate()));
        boolean canInteract = role == FundingRole.GUEST && now.isBefore(funding.deadlineAt()) && !progress.status().isFinal();
        boolean hasMessage = mine != null && mine.message() != null;
        boolean hasMoneyParticipation = mine != null && mine.depositStatus() != DepositStatus.MESSAGE_ONLY;
        // 저장 스키마에 펀딩 제목이 따로 없어 대표 상품 이름을 사용한다.
        String fundingName = items.isEmpty() ? funding.recipientName() : items.getFirst().name();
        return new Detail(fundingId, fundingName, funding.type(), funding.recipientName(), names.get(funding.ownerId()),
                role, funding.endDate(), daysLeft, progress.status(), funding.canceledAt(), items,
                items.stream().mapToLong(Product::price).sum(), funding.goalAmount(), progress.confirmedAmount(),
                progress.pendingAmount(), progress.availableAmount(), progress.shortfallAmount(),
                progress.achievementRate(), progress.participantCount(), preview, mine,
                canInteract && progress.status() == FundingStatus.IN_PROGRESS && !hasMoneyParticipation,
                canInteract && !hasMessage, canInteract && hasMessage);
    }

    private Product product(Item item) {
        String imageUrl = item.imageKey() == null ? null : images.url(item.imageKey());
        return new Product(item.name(), item.price(), item.storeName(), item.url(), imageUrl);
    }

    private static MyParticipation myParticipation(OwnParticipation row) {
        var notice = row.notice();
        Instant participatedAt = notice.notifiedAt() == null ? row.createdAt() : notice.notifiedAt();
        return new MyParticipation(notice.id(), notice.notifiedAmount(), notice.status(),
                notice.notifiedAt(), participatedAt, row.message());
    }
}
