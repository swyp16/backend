package kr.moadream.support.application.service;

import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.GetMemberQuery;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.support.application.port.inbound.InquiryAlreadyAnsweredException;
import kr.moadream.support.application.port.inbound.InquiryUseCase;
import kr.moadream.support.application.port.outbound.InquiryPort;
import kr.moadream.support.domain.Inquiry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class InquiryService implements InquiryUseCase {

    private final InquiryPort inquiries;
    private final LockMemberUseCase lockMember;
    private final GetMemberQuery getMember;

    InquiryService(InquiryPort inquiries, LockMemberUseCase lockMember, GetMemberQuery getMember) {
        this.inquiries = inquiries;
        this.lockMember = lockMember;
        this.getMember = getMember;
    }

    @Override
    @Transactional
    public Inquiry create(String memberId, Inquiry.Category category, String title, String content) {
        lockActiveMember(memberId);
        return inquiries.create(memberId, category, title, content);
    }

    @Override
    public PageResponse<Inquiry.Summary> list(String memberId, PageQuery query) {
        getMember.getMe(memberId);
        return PageResponse.of(inquiries.findPage(memberId, query), query, inquiries.countByMemberId(memberId));
    }

    @Override
    public Inquiry get(String memberId, String inquiryId) {
        getMember.getMe(memberId);
        return inquiries.findOwned(memberId, inquiryId).orElseThrow(NotFoundException::new);
    }

    @Override
    @Transactional
    public void delete(String memberId, String inquiryId) {
        lockActiveMember(memberId);
        // 답변 저장과 삭제가 겹쳐도 잠근 행의 상태를 확인한 뒤 삭제한다.
        Inquiry.Status status = inquiries.lockOwnedStatus(memberId, inquiryId).orElseThrow(NotFoundException::new);
        if (status == Inquiry.Status.ANSWERED) {
            throw new InquiryAlreadyAnsweredException();
        }
        inquiries.deleteById(inquiryId);
    }

    private void lockActiveMember(String memberId) {
        if (!lockMember.lockActive(memberId)) {
            throw new MemberNotFoundException();
        }
    }
}
