package kr.moadream.funding.adapter.inbound.web;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.application.port.inbound.FundingCancelNotAllowedException;
import kr.moadream.funding.domain.FundingStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** mock 회원이 연 펀딩(내 활동 mock 의 개설 목록, 개설 mock 이 준 펀딩)만 안다. 나머지는 404다. */
@RestController
@Profile("mock")
class FundingCancellationMockController implements FundingCancellationApi {

    private static final Set<String> CANCELABLE = Set.of("Mock0Fund001",
            FundingOpeningMockController.OPENED_MY_WISH_ID, FundingOpeningMockController.OPENED_SURPRISE_ID);
    private static final Set<String> ENDED = Set.of("Mock0Fund003", "Mock0Fund004");
    private static final String CANCELED = "Mock0Fund005";
    private static final Instant CANCELED_AT = Instant.parse("2026-11-20T05:30:00Z");

    private final Clock clock;

    FundingCancellationMockController(Clock clock) {
        this.clock = clock;
    }

    @Override
    public CancelFundingResponse cancel(String memberId, String fundingId) {
        if (CANCELED.equals(fundingId)) {
            return new CancelFundingResponse(fundingId, FundingStatus.CANCELED, CANCELED_AT);
        }
        if (ENDED.contains(fundingId)) {
            throw new FundingCancelNotAllowedException();
        }
        if (!CANCELABLE.contains(fundingId)) {
            throw new NotFoundException();
        }
        return new CancelFundingResponse(fundingId, FundingStatus.CANCELED, Instant.now(clock));
    }
}
