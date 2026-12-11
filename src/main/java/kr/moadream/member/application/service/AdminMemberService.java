package kr.moadream.member.application.service;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase;
import kr.moadream.member.application.port.outbound.AdminMemberPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** 목록의 건수와 행을 같은 스냅샷에서 읽도록 REPEATABLE READ로 연다. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
class AdminMemberService implements ReadAdminMemberUseCase {

    private final AdminMemberPort members;

    AdminMemberService(AdminMemberPort members) {
        this.members = members;
    }

    @Override
    public PageResponse<AdminMember> search(Search search, Status status, PageQuery query) {
        return members.search(search, status, query);
    }

    @Override
    public StatusCounts countByStatus(Search search) {
        return members.countByStatus(search);
    }

    @Override
    public AdminMember get(String memberId) {
        return members.findById(memberId).orElseThrow(MemberNotFoundException::new);
    }
}
