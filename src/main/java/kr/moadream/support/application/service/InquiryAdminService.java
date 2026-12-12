package kr.moadream.support.application.service;

import java.time.Clock;
import java.time.Instant;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.application.port.inbound.InquiryAdminUseCase;
import kr.moadream.support.application.port.inbound.InquiryAlreadyAnsweredException;
import kr.moadream.support.application.port.inbound.InquiryNotFoundException;
import kr.moadream.support.application.port.outbound.InquiryPort;
import kr.moadream.support.domain.Inquiry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class InquiryAdminService implements InquiryAdminUseCase {

    private final InquiryPort inquiries;
    private final Clock clock;

    InquiryAdminService(InquiryPort inquiries, Clock clock) {
        this.inquiries = inquiries;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<Inquiry.Summary> list(Inquiry.Status status, Inquiry.Category category, PageQuery query) {
        return PageResponse.of(inquiries.findAdminPage(status, category, query), query,
                inquiries.countAdminInquiries(status, category));
    }

    @Override
    public Inquiry get(String id) {
        return inquiries.findById(id).orElseThrow(InquiryNotFoundException::new);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void answer(String id, String answer) {
        Inquiry.Status status = inquiries.lockStatus(id).orElseThrow(InquiryNotFoundException::new);
        if (status == Inquiry.Status.ANSWERED) {
            throw InquiryAlreadyAnsweredException.duplicateAnswer();
        }
        inquiries.registerAnswer(id, answer, Instant.now(clock));
    }
}
