package kr.moadream.terms.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.terms.domain.TermsType;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class TermsAdminMockController implements TermsAdminApi {

    private static final LocalDate EFFECTIVE_DATE = LocalDate.parse("2026-12-01");
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T01:00:00Z");

    @Override
    public TermsAdminResponse registerTerms(TermsAdminRequest request) {
        return new TermsAdminResponse("000000000001", request.type().name(), 1, request.content(),
                request.effectiveDate());
    }

    @Override
    public PageResponse<TermsAdminSummaryResponse> searchTerms(PageQuery query, TermsType type) {
        TermsAdminSummaryResponse item = new TermsAdminSummaryResponse("000000000001", type.name(), 1,
                EFFECTIVE_DATE, true, CREATED_AT);
        return PageResponse.of(query.page() == 0 ? List.of(item) : List.of(), query, 1);
    }

    @Override
    public TermsAdminDetailResponse getTerms(String id) {
        return new TermsAdminDetailResponse(id, TermsType.TERMS_OF_SERVICE.name(), 1, "제1조 (목적)\n이 약관은 예시입니다.",
                EFFECTIVE_DATE, true, CREATED_AT);
    }
}
