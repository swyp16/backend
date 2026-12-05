package kr.moadream.faq.adapter.inbound.web;

import java.util.List;
import kr.moadream.faq.application.port.inbound.ListFaqsUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FaqController implements FaqApi {

    private final ListFaqsUseCase listFaqs;

    FaqController(ListFaqsUseCase listFaqs) {
        this.listFaqs = listFaqs;
    }

    @Override
    public List<FaqResponse> listFaqs() {
        return listFaqs.listFaqs().stream()
                .map(faq -> new FaqResponse(faq.question(), faq.answer()))
                .toList();
    }
}
