package kr.moadream.terms.adapter.inbound.web;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.terms.application.port.inbound.ReadAdminTermsUseCase;
import kr.moadream.terms.application.port.inbound.ReadAdminTermsUseCase.AdminTerms;
import kr.moadream.terms.application.port.inbound.RegisterTermsUseCase;
import kr.moadream.terms.domain.TermsType;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class TermsAdminController implements TermsAdminApi {

    private final RegisterTermsUseCase registerTerms;
    private final ReadAdminTermsUseCase readTerms;

    TermsAdminController(RegisterTermsUseCase registerTerms, ReadAdminTermsUseCase readTerms) {
        this.registerTerms = registerTerms;
        this.readTerms = readTerms;
    }

    @Override
    public TermsAdminResponse registerTerms(TermsAdminRequest request) {
        return TermsAdminResponse.from(
                registerTerms.register(request.type(), request.content(), request.effectiveDate()));
    }

    @Override
    public PageResponse<TermsAdminSummaryResponse> searchTerms(PageQuery query, TermsType type) {
        PageResponse<AdminTerms> page = readTerms.search(type, query);
        return PageResponse.of(page.items().stream().map(TermsAdminSummaryResponse::from).toList(), query,
                page.totalCount());
    }

    @Override
    public TermsAdminDetailResponse getTerms(String id) {
        return TermsAdminDetailResponse.from(readTerms.get(id));
    }
}
