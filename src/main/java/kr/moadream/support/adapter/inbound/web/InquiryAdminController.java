package kr.moadream.support.adapter.inbound.web;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.application.port.inbound.InquiryAdminUseCase;
import kr.moadream.support.domain.Inquiry;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class InquiryAdminController implements InquiryAdminApi {

    private final InquiryAdminUseCase inquiries;

    InquiryAdminController(InquiryAdminUseCase inquiries) {
        this.inquiries = inquiries;
    }

    @Override
    public PageResponse<InquirySummaryResponse> list(Inquiry.Status status, Inquiry.Category category, PageQuery query) {
        var page = inquiries.list(status, category, query);
        return PageResponse.of(page.items().stream().map(InquirySummaryResponse::from).toList(), query, page.totalCount());
    }

    @Override
    public InquiryResponse get(String id) {
        return InquiryResponse.from(inquiries.get(id));
    }

    @Override
    public void answer(String id, InquiryAnswerRequest request) {
        inquiries.answer(id, request.answer());
    }
}
