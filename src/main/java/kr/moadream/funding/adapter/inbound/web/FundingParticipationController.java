package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FundingParticipationController implements FundingParticipationApi {

    private final FundingParticipationUseCase participations;

    FundingParticipationController(FundingParticipationUseCase participations) {
        this.participations = participations;
    }

    @Override
    public FundingAmountLimitResponse amountLimit(String memberId, String fundingId) {
        return FundingAmountLimitResponse.from(participations.amountLimit(memberId, fundingId));
    }

    @Override
    public FundingTransferGuideResponse transferGuide(String memberId, String fundingId, long amount) {
        return FundingTransferGuideResponse.from(participations.transferGuide(memberId, fundingId, amount));
    }

    @Override
    public FundingParticipationResponse notifyTransfer(String memberId, String fundingId,
            FundingParticipationRequest request) {
        return FundingParticipationResponse.from(
                participations.notifyTransfer(memberId, fundingId, request.amount(), request.message()));
    }
}
