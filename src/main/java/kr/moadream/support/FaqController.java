package kr.moadream.support;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FaqController implements FaqApi {

    private final FaqService faqService;

    FaqController(FaqService faqService) {
        this.faqService = faqService;
    }

    @Override
    public List<FaqResponse> listFaqs() {
        return faqService.listFaqs();
    }
}
