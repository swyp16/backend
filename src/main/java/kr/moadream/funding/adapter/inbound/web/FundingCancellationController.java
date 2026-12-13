package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.CancelFundingUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FundingCancellationController implements FundingCancellationApi {

    private final CancelFundingUseCase cancelFunding;

    FundingCancellationController(CancelFundingUseCase cancelFunding) {
        this.cancelFunding = cancelFunding;
    }

    @Override
    public CancelFundingResponse cancel(String memberId, String fundingId) {
        return CancelFundingResponse.from(cancelFunding.cancel(memberId, fundingId));
    }
}
