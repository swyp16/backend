package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Search;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Summary;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FundingAdminController implements FundingAdminApi {

    private final ReadAdminFundingUseCase readFundings;

    FundingAdminController(ReadAdminFundingUseCase readFundings) {
        this.readFundings = readFundings;
    }

    @Override
    public PageResponse<FundingAdminSummaryResponse> search(PageQuery query, String q, FundingStatus status,
            FundingType type, String ownerId) {
        PageResponse<Summary> page = readFundings.search(new Search(q, status, type, ownerId), query);
        return PageResponse.of(page.items().stream().map(FundingAdminSummaryResponse::from).toList(), query,
                page.totalCount());
    }

    @Override
    public FundingAdminDetailResponse get(String id) {
        return FundingAdminDetailResponse.from(readFundings.get(id));
    }
}
