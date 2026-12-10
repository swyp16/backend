package kr.moadream.member.adapter.inbound.web;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.AdminMember;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Search;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import kr.moadream.member.domain.SocialProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class MemberAdminController implements MemberAdminApi {

    private final ReadAdminMemberUseCase readMembers;
    private final WithdrawMemberUseCase withdrawMember;

    MemberAdminController(ReadAdminMemberUseCase readMembers, WithdrawMemberUseCase withdrawMember) {
        this.readMembers = readMembers;
        this.withdrawMember = withdrawMember;
    }

    @Override
    public PageResponse<MemberAdminResponse> search(PageQuery query, String q, SocialProvider provider,
            ReadAdminMemberUseCase.Status status) {
        PageResponse<AdminMember> page = readMembers.search(new Search(q, provider), status, query);
        return PageResponse.of(page.items().stream().map(MemberAdminResponse::from).toList(), query,
                page.totalCount());
    }

    @Override
    public MemberAdminCountsResponse counts(String q, SocialProvider provider) {
        return MemberAdminCountsResponse.from(readMembers.countByStatus(new Search(q, provider)));
    }

    @Override
    public MemberAdminResponse get(String id) {
        return MemberAdminResponse.from(readMembers.get(id));
    }

    @Override
    public void withdraw(String id) {
        withdrawMember.withdraw(id);
    }
}
