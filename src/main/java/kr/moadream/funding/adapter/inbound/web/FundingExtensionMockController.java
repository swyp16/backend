package kr.moadream.funding.adapter.inbound.web;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.FundingExtensionException;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** mock 회원이 연 펀딩(내 활동 mock 의 개설 목록, 개설 mock 이 준 펀딩)만 안다. 나머지는 404다. */
@RestController
@Profile("mock")
class FundingExtensionMockController implements FundingExtensionApi {

    /** 펀딩 ID → 연장한 뒤 남는 횟수. */
    private static final Map<String, Integer> REMAINING_AFTER = Map.of(
            "Mock0Fund001", Policy.FUNDING_EXTENSION_MAX_COUNT - 1,
            FundingOpeningMockController.OPENED_MY_WISH_ID, 0);
    private static final String EXHAUSTED = FundingOpeningMockController.OPENED_SURPRISE_ID;
    private static final Set<String> NOT_IN_PROGRESS = Set.of("Mock0Fund003", "Mock0Fund004", "Mock0Fund005");

    @Override
    public ExtendFundingResponse extend(String memberId, String fundingId, ExtendFundingRequest request) {
        if (NOT_IN_PROGRESS.contains(fundingId)) {
            throw FundingExtensionException.notAllowed();
        }
        if (EXHAUSTED.equals(fundingId)) {
            throw FundingExtensionException.limitExceeded();
        }
        Integer remaining = REMAINING_AFTER.get(fundingId);
        if (remaining == null) {
            throw new NotFoundException();
        }
        if (request.endDate().isAfter(LocalDate.MAX.minus(Policy.FUNDING_EXTENSION_PERIOD))) {
            throw FundingExtensionException.notAllowed();
        }
        LocalDate extended = request.endDate().plus(Policy.FUNDING_EXTENSION_PERIOD);
        return new ExtendFundingResponse(fundingId, request.endDate(), extended, remaining);
    }
}
