package kr.moadream.member.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.AdminMember;
import kr.moadream.member.domain.SocialProvider;

record MemberAdminResponse(String id, SocialProvider provider, String name, String email, Instant joinedAt,
        Instant termsAgreedAt, Instant withdrawnAt) {

    static MemberAdminResponse from(AdminMember member) {
        return new MemberAdminResponse(member.id(), member.provider(), member.name(), member.email(),
                member.joinedAt(), member.termsAgreedAt(), member.withdrawnAt());
    }
}
