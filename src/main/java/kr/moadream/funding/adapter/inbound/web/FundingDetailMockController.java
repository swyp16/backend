package kr.moadream.funding.adapter.inbound.web;

import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.CONFIRMED;
import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.MESSAGE_ONLY;
import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.PENDING;
import static kr.moadream.funding.domain.FundingParticipation.DepositStatus.UNPAID;
import static kr.moadream.funding.domain.FundingRole.GUEST;
import static kr.moadream.funding.domain.FundingStatus.ACHIEVED;
import static kr.moadream.funding.domain.FundingStatus.FAILED;
import static kr.moadream.funding.domain.FundingStatus.IN_PROGRESS;
import static kr.moadream.funding.domain.FundingStatus.PARTICIPATION_CLOSED;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.Policy;
import kr.moadream.funding.adapter.inbound.web.FundingCollectionMockData.Funding;
import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery.Detail;
import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery.MyParticipation;
import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery.Product;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class FundingDetailMockController implements FundingDetailApi {

    private static final LocalDate DEADLINE = LocalDate.of(2026, 12, 20);
    private static final Instant PARTICIPATED_AT = Instant.parse("2026-11-18T14:40:00Z");
    private static final String MESSAGE = "지윤아 생일 축하해!";

    @Override
    public FundingDetailResponse get(String memberId, String fundingId) {
        Funding ownerFixture = FundingCollectionMockData.FUNDINGS.get(fundingId);
        if (ownerFixture != null) {
            return FundingDetailResponse.from(ownerDetail(ownerFixture));
        }
        return FundingDetailResponse.from(switch (fundingId) {
            case "Mock0Fund002" -> guestDetail(fundingId, IN_PROGRESS, null);
            case "Mock0Fund006" -> guestDetail(fundingId, ACHIEVED, null);
            case "Mock0Fund012" -> guestDetail(fundingId, PARTICIPATION_CLOSED, null);
            case "Mock0Fund015" -> guestDetail(fundingId, IN_PROGRESS, mine(PENDING, MESSAGE));
            case "Mock0Fund016" -> guestDetail(fundingId, IN_PROGRESS, mine(MESSAGE_ONLY, MESSAGE));
            case "Mock0Fund017" -> guestDetail(fundingId, IN_PROGRESS, mine(PENDING, null));
            case "Mock0Fund018" -> guestDetail(fundingId, FAILED, mine(PENDING, MESSAGE));
            case "Mock0Fund019" -> guestDetail(fundingId, IN_PROGRESS, mine(UNPAID, null));
            default -> throw new NotFoundException();
        });
    }

    private static Detail ownerDetail(Funding funding) {
        boolean myWish = FundingOpeningMockController.OPENED_MY_WISH_ID.equals(funding.id());
        long confirmed = sum(funding, CONFIRMED);
        long pending = sum(funding, PENDING);
        List<String> names = funding.participations().stream()
                .filter(row -> row.depositStatus() == CONFIRMED || row.depositStatus() == PENDING)
                .map(CollectionParticipationResponse::participantName).toList();
        List<Product> items = List.of(new Product(funding.title(), funding.goalAmount(), "필름하우스",
                "https://example.com/products/camera", null));
        return detail(funding.id(), myWish ? FundingType.MY_WISH : FundingType.SURPRISE, FundingRole.OWNER,
                funding.status(), funding.title(), funding.goalAmount(), confirmed, pending, names.size(),
                names.stream().limit(Policy.FUNDING_PARTICIPANT_PREVIEW_LIMIT).toList(), null, items,
                funding.endDate() == null ? DEADLINE : funding.endDate(),
                funding.daysToEnd() == null ? 0 : funding.daysToEnd());
    }

    private static long sum(Funding funding, DepositStatus status) {
        return funding.participations().stream().filter(row -> row.depositStatus() == status)
                .mapToLong(CollectionParticipationResponse::notifiedAmount).sum();
    }

    private static Detail guestDetail(String fundingId, FundingStatus status, MyParticipation mine) {
        long confirmed = switch (status) {
            case ACHIEVED -> 189_000L;
            case PARTICIPATION_CLOSED -> 144_000L;
            default -> 87_000L;
        };
        long pending = status == ACHIEVED ? 0 : 45_000L;
        List<Product> items = List.of(
                new Product("35mm 자동 필름 카메라", 149_000L, "필름하우스", "https://example.com/camera", null),
                new Product("컬러 필름 3롤 세트", 40_000L, "포토마켓", "https://example.com/film", null));
        return detail(fundingId, FundingType.SURPRISE, GUEST, status, "지윤 생일 선물", 189_000L,
                confirmed, pending, 7, List.of("다인", "유나"), mine, items, DEADLINE, status == FAILED ? 0 : 4);
    }

    private static Detail detail(String id, FundingType type, FundingRole role, FundingStatus status, String name,
            long goal, long confirmed, long pending, int count, List<String> names, MyParticipation mine,
            List<Product> items, LocalDate endDate, long daysLeft) {
        boolean canInteract = role == GUEST && !status.isFinal();
        boolean hasMessage = mine != null && mine.message() != null;
        Instant canceledAt = status == FundingStatus.CANCELED ? PARTICIPATED_AT : null;
        return new Detail(id, name, type, type == FundingType.MY_WISH ? "김유나" : "지윤", "김유나",
                role, endDate, daysLeft, status, canceledAt, items, items.stream().mapToLong(Product::price).sum(),
                goal, confirmed, pending, Math.max(0, goal - confirmed - pending), Math.max(0, goal - confirmed),
                confirmed * 100 / goal, count, names, mine,
                canInteract && status == IN_PROGRESS && (mine == null || mine.depositStatus() == MESSAGE_ONLY),
                canInteract && !hasMessage, canInteract && hasMessage);
    }

    private static MyParticipation mine(DepositStatus status, String message) {
        boolean money = status != MESSAGE_ONLY;
        return new MyParticipation("Mock0Part012", money ? 20_000L : 0L, status,
                money ? PARTICIPATED_AT : null, PARTICIPATED_AT, message);
    }
}
