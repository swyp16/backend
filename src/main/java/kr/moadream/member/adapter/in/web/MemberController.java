package kr.moadream.member.adapter.in.web;

import kr.moadream.member.application.port.in.GetMemberQuery;
import kr.moadream.member.application.port.in.MemberProfile;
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
