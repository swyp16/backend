package kr.moadream.terms;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class TermsController implements TermsApi {

    private final TermsService termsService;

    TermsController(TermsService termsService) {
        this.termsService = termsService;
    }

    @Override
    public List<TermsResponse> getAll() {
        return termsService.getAll();
    }

    @Override
    public TermsResponse get(String type) {
        return termsService.get(type);
    }
}
