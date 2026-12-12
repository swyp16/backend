package kr.moadream.support.adapter.inbound.web;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.application.port.inbound.InquiryUseCase;
import kr.moadream.support.domain.Inquiry;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class InquiryController implements InquiryApi {

    private final InquiryUseCase inquiries;

    InquiryController(InquiryUseCase inquiries) {
        this.inquiries = inquiries;
    }

    @Override
    public InquiryResponse create(String memberId, InquiryRequest request) {
        return InquiryResponse.from(inquiries.create(memberId, request.category(), request.title(), request.content()));
    }

    @Override
    public PageResponse<InquirySummaryResponse> list(String memberId, PageQuery query) {
        PageResponse<Inquiry.Summary> page = inquiries.list(memberId, query);
        return PageResponse.of(page.items().stream().map(InquirySummaryResponse::from).toList(), query,
                page.totalCount());
    }

    @Override
    public InquiryResponse get(String memberId, String inquiryId) {
        return InquiryResponse.from(inquiries.get(memberId, inquiryId));
    }

    @Override
    public void delete(String memberId, String inquiryId) {
        inquiries.delete(memberId, inquiryId);
    }
}
