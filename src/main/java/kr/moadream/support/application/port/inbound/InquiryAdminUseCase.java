package kr.moadream.support.application.port.inbound;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.domain.Inquiry;

public interface InquiryAdminUseCase {

    PageResponse<Inquiry.Summary> list(Inquiry.Status status, Inquiry.Category category, PageQuery query);

    Inquiry get(String id);

    void answer(String id, String answer);
}
