package kr.moadream.member.adapter.inbound.web;

import kr.moadream.member.application.port.inbound.GetMemberQuery;
import kr.moadream.member.application.port.inbound.MemberProfile;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class MemberController implements MemberApi {

    private final GetMemberQuery getMember;

    MemberController(GetMemberQuery getMember) {
        this.getMember = getMember;
    }

    @Override
    public MemberResponse getMe(String memberId) {
        MemberProfile profile = getMember.getMe(memberId);
        return new MemberResponse(profile.id(), profile.name(), profile.email());
    }
}
