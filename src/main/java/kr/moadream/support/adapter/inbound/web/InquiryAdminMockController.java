package kr.moadream.support.adapter.inbound.web;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.application.port.inbound.InquiryAlreadyAnsweredException;
import kr.moadream.support.application.port.inbound.InquiryNotFoundException;
import kr.moadream.support.domain.Inquiry;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class InquiryAdminMockController implements InquiryAdminApi {

    @Override
    public PageResponse<InquirySummaryResponse> list(Inquiry.Status status, Inquiry.Category category, PageQuery query) {
        var matches = InquiryMockController.INQUIRIES.stream()
                .filter(inquiry -> status == null || inquiry.status() == status)
                .filter(inquiry -> category == null || inquiry.category() == category)
                .toList();
        var items = matches.stream().skip(query.offset()).limit(query.size()).map(InquiryResponse::toSummary).toList();
        return PageResponse.of(items, query, matches.size());
    }

    @Override
    public InquiryResponse get(String id) {
        return InquiryMockController.INQUIRIES.stream().filter(inquiry -> inquiry.id().equals(id)).findFirst()
                .orElseThrow(InquiryNotFoundException::new);
    }

    @Override
    public void answer(String id, InquiryAnswerRequest request) {
        if (get(id).status() == Inquiry.Status.ANSWERED) {
            throw InquiryAlreadyAnsweredException.duplicateAnswer();
        }
    }
}
