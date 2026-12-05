package kr.moadream.faq.adapter.inbound.web;

import java.util.List;
import kr.moadream.faq.application.port.inbound.ManageFaqUseCase;
import kr.moadream.faq.application.port.inbound.ReadAdminFaqUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FaqAdminController implements FaqAdminApi {

    private final ReadAdminFaqUseCase readFaqs;
    private final ManageFaqUseCase manageFaqs;

    FaqAdminController(ReadAdminFaqUseCase readFaqs, ManageFaqUseCase manageFaqs) {
        this.readFaqs = readFaqs;
        this.manageFaqs = manageFaqs;
    }

    @Override
    public List<FaqAdminResponse> listAdminFaqs() {
        return readFaqs.listAdminFaqs().stream().map(FaqAdminResponse::from).toList();
    }

    @Override
    public FaqAdminResponse getFaq(String id) {
        return FaqAdminResponse.from(readFaqs.getFaq(id));
    }

    @Override
    public FaqAdminResponse registerFaq(FaqAdminContentRequest request) {
        return FaqAdminResponse.from(manageFaqs.registerFaq(request.question(), request.answer()));
    }

    @Override
    public FaqAdminResponse updateFaq(String id, FaqAdminContentRequest request) {
        return FaqAdminResponse.from(manageFaqs.updateFaq(id, request.question(), request.answer()));
    }

    @Override
    public FaqAdminResponse changeVisibility(String id, FaqAdminVisibilityRequest request) {
        return FaqAdminResponse.from(manageFaqs.changeVisibility(id, request.visible()));
    }
}
