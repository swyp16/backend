package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.OpenFundingUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FundingOpeningController implements FundingOpeningApi {

    private final OpenFundingUseCase openFunding;

    FundingOpeningController(OpenFundingUseCase openFunding) {
        this.openFunding = openFunding;
    }

    @Override
    public OpenFundingResponse open(String memberId, OpenFundingRequest request) {
        return OpenFundingResponse.from(openFunding.open(memberId, request.toCommand()));
    }
}
