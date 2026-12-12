package kr.moadream.support.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.application.port.inbound.InquiryAlreadyAnsweredException;
import kr.moadream.support.domain.Inquiry;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class InquiryMockController implements InquiryApi {

    private static final InquiryResponse WAITING = new InquiryResponse("MockInquiry1", Inquiry.Category.SERVICE_ERROR,
            "링크 복사 버튼이 안 눌려요", Instant.parse("2026-11-20T00:15:00Z"), Inquiry.Status.WAITING,
            "펀딩 화면에서 링크 복사 버튼을 눌러도 링크가 복사되지 않아요.", null, null);
    private static final InquiryResponse ANSWERED = new InquiryResponse("MockInquiry2", Inquiry.Category.TRANSFER,
            "송금했다고 알렸는데 아직 확인 대기예요", Instant.parse("2026-11-17T01:12:00Z"), Inquiry.Status.ANSWERED,
            "송금하고 알림을 보냈는데 아직 확인 대기 상태예요.",
            "펀딩 개설자가 입금 내역을 확인할 수 있어요.", Instant.parse("2026-11-17T06:30:00Z"));
    private static final List<InquiryResponse> INQUIRIES = List.of(WAITING, ANSWERED);

    @Override
    public InquiryResponse create(String memberId, InquiryRequest request) {
        return WAITING;
    }

    @Override
    public PageResponse<InquirySummaryResponse> list(String memberId, PageQuery query) {
        var items = INQUIRIES.stream().skip(query.offset()).limit(query.size())
                .map(InquiryResponse::toSummary).toList();
        return PageResponse.of(items, query, INQUIRIES.size());
    }

    @Override
    public InquiryResponse get(String memberId, String inquiryId) {
        return INQUIRIES.stream().filter(inquiry -> inquiry.id().equals(inquiryId)).findFirst()
                .orElseThrow(NotFoundException::new);
    }

    @Override
    public void delete(String memberId, String inquiryId) {
        if (get(memberId, inquiryId).status() == Inquiry.Status.ANSWERED) {
            throw new InquiryAlreadyAnsweredException();
        }
    }
}
