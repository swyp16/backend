package kr.moadream.faq.adapter.inbound.web;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class FaqMockController implements FaqApi {

    @Override
    public List<FaqResponse> listFaqs() {
        return FaqCatalog.FAQS;
    }
}
