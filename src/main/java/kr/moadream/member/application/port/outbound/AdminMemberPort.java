package kr.moadream.member.application.port.outbound;

import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.AdminMember;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Search;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Status;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.StatusCounts;

public interface AdminMemberPort {

    PageResponse<AdminMember> search(Search search, Status status, PageQuery query);

    StatusCounts countByStatus(Search search);

    Optional<AdminMember> findById(String id);
}
