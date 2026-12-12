package kr.moadream.support.application.port.outbound;

import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.support.domain.Inquiry;

public interface InquiryPort {

    Inquiry create(String memberId, Inquiry.Category category, String title, String content);

    List<Inquiry.Summary> findPage(String memberId, PageQuery query);

    long countByMemberId(String memberId);

    Optional<Inquiry> findOwned(String memberId, String inquiryId);

    Optional<Inquiry.Status> lockOwnedStatus(String memberId, String inquiryId);

    void deleteById(String inquiryId);
}
