package kr.moadream.terms.adapter.inbound.web;

import kr.moadream.terms.application.port.inbound.RegisterTermsUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class TermsAdminController implements TermsAdminApi {

    private final RegisterTermsUseCase registerTerms;

    TermsAdminController(RegisterTermsUseCase registerTerms) {
        this.registerTerms = registerTerms;
    }

    @Override
    public TermsAdminResponse registerTerms(TermsAdminRequest request) {
        return TermsAdminResponse.from(
                registerTerms.register(request.type(), request.content(), request.effectiveDate()));
    }
}
