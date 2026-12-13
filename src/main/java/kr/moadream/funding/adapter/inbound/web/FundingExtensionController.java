package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.ExtendFundingUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FundingExtensionController implements FundingExtensionApi {

    private final ExtendFundingUseCase extendFunding;

    FundingExtensionController(ExtendFundingUseCase extendFunding) {
        this.extendFunding = extendFunding;
    }

    @Override
    public ExtendFundingResponse extend(String memberId, String fundingId, ExtendFundingRequest request) {
        return ExtendFundingResponse.from(extendFunding.extend(memberId, fundingId, request.endDate()));
    }
}
