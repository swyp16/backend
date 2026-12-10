package kr.moadream.terms.adapter.inbound.web;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class TermsAdminMockController implements TermsAdminApi {

    @Override
    public TermsAdminResponse registerTerms(TermsAdminRequest request) {
        return new TermsAdminResponse("000000000001", request.type().name(), 1, request.content(),
                request.effectiveDate());
    }
}
