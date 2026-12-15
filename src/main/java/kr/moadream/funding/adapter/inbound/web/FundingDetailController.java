package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FundingDetailController implements FundingDetailApi {

    private final GetFundingDetailQuery fundings;

    FundingDetailController(GetFundingDetailQuery fundings) {
        this.fundings = fundings;
    }

    @Override
    public FundingDetailResponse get(String memberId, String fundingId) {
        return FundingDetailResponse.from(fundings.get(memberId, fundingId));
    }
}
