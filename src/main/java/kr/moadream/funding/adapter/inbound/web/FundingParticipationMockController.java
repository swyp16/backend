package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.application.port.inbound.FundingParticipationException;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class FundingParticipationMockController implements FundingParticipationApi {

    private static final long AVAILABLE_AMOUNT = 57_000L;
    private static final String OWNER_NAME = "유나";
    private static final Instant NOTIFIED_AT = Instant.parse("2026-11-18T14:40:00Z");

    @Override
    public FundingAmountLimitResponse amountLimit(String memberId, String fundingId) {
        requireOpen(fundingId);
        return new FundingAmountLimitResponse(fundingId, "지윤 생일 선물", AVAILABLE_AMOUNT);
    }

    @Override
    public FundingTransferGuideResponse transferGuide(String memberId, String fundingId, long amount) {
        requireWithinLimit(fundingId, amount);
        return new FundingTransferGuideResponse("004", "KB국민은행", "123456-78-901234", "김유나", amount);
    }

    @Override
    public FundingParticipationResponse notifyTransfer(String memberId, String fundingId,
            FundingParticipationRequest request) {
        requireOpen(fundingId);
        if ("Mock0Fund015".equals(fundingId)) {
            throw FundingParticipationException.alreadyNotified("Mock0Part013", NOTIFIED_AT, 20_000L, DepositStatus.PENDING);
        }
        requireAmountWithinLimit(request.amount());
        boolean messageWritten = request.message() != null && !request.message().isBlank();
        return new FundingParticipationResponse("Mock0Part012", OWNER_NAME, request.amount(), DepositStatus.PENDING,
                NOTIFIED_AT, messageWritten);
    }

    private static void requireWithinLimit(String fundingId, long amount) {
        requireOpen(fundingId);
        requireAmountWithinLimit(amount);
    }

    private static void requireAmountWithinLimit(long amount) {
        if (amount > AVAILABLE_AMOUNT) {
            throw FundingParticipationException.exceedsLimit(AVAILABLE_AMOUNT);
        }
    }

    private static void requireOpen(String fundingId) {
        switch (fundingId) {
            case "Mock0Fund002", "Mock0Fund015" -> { }
            case "Mock0Fund012", "Mock0Fund006" -> throw FundingParticipationException.closed();
            case "Mock0Fund001", FundingOpeningMockController.OPENED_MY_WISH_ID,
                 FundingOpeningMockController.OPENED_SURPRISE_ID -> throw FundingParticipationException.ownFunding();
            default -> throw new NotFoundException();
        }
    }
}
