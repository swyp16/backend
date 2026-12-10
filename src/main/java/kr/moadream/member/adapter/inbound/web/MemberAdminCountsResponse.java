package kr.moadream.member.adapter.inbound.web;

import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.StatusCounts;

record MemberAdminCountsResponse(long activeCount, long withdrawnCount) {

    static MemberAdminCountsResponse from(StatusCounts counts) {
        return new MemberAdminCountsResponse(counts.activeCount(), counts.withdrawnCount());
    }
}
