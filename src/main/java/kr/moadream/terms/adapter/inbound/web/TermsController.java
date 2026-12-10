package kr.moadream.terms.adapter.inbound.web;

import java.util.List;
import kr.moadream.terms.application.port.inbound.GetTermsQuery;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class TermsController implements TermsApi {

    private final GetTermsQuery terms;

    TermsController(GetTermsQuery terms) {
        this.terms = terms;
    }

    @Override
    public List<TermsResponse> getAll() {
        return terms.listActive().stream().map(TermsResponse::from).toList();
    }

    @Override
    public TermsResponse get(String type) {
        return TermsResponse.from(terms.getActive(type));
    }
}
