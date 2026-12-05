package kr.moadream.faq.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import kr.moadream.faq.application.port.inbound.FaqNotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class FaqAdminMockController implements FaqAdminApi {

    private static final String ID = "000000000001";
    private static final FaqResponse SAMPLE = FaqCatalog.FAQS.getFirst();

    @Override
    public List<FaqAdminResponse> listAdminFaqs() {
        return List.of(getFaq(ID));
    }

    @Override
    public FaqAdminResponse getFaq(String id) {
        requireSample(id);
        return response(SAMPLE.question(), SAMPLE.answer(), true);
    }

    @Override
    public FaqAdminResponse registerFaq(FaqAdminContentRequest request) {
        return response(request.question(), request.answer(), true);
    }

    @Override
    public FaqAdminResponse updateFaq(String id, FaqAdminContentRequest request) {
        requireSample(id);
        return response(request.question(), request.answer(), true);
    }

    @Override
    public FaqAdminResponse changeVisibility(String id, FaqAdminVisibilityRequest request) {
        requireSample(id);
        return response(SAMPLE.question(), SAMPLE.answer(), request.visible());
    }

    private static void requireSample(String id) {
        if (!ID.equals(id)) {
            throw new FaqNotFoundException();
        }
    }

    private static FaqAdminResponse response(String question, String answer, boolean visible) {
        return new FaqAdminResponse(ID, question, answer, 0, visible, Instant.EPOCH);
    }
}
