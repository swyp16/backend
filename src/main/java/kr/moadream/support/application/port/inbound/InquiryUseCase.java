package kr.moadream.support.application.port.inbound;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.domain.Inquiry;

public interface InquiryUseCase {

    Inquiry create(String memberId, Inquiry.Category category, String title, String content);

    PageResponse<Inquiry.Summary> list(String memberId, PageQuery query);

    Inquiry get(String memberId, String inquiryId);

    void delete(String memberId, String inquiryId);
}
