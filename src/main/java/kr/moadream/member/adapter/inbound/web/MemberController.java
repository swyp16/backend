package kr.moadream.member.adapter.inbound.web;

import kr.moadream.member.application.port.inbound.GetMemberQuery;
import kr.moadream.member.application.port.inbound.MemberProfile;
import kr.moadream.member.application.port.inbound.UpdateMemberNameUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class MemberController implements MemberApi {

    private final GetMemberQuery getMember;
    private final UpdateMemberNameUseCase updateMemberName;

    MemberController(GetMemberQuery getMember, UpdateMemberNameUseCase updateMemberName) {
        this.getMember = getMember;
        this.updateMemberName = updateMemberName;
    }

    @Override
    public MemberResponse getMe(String memberId) {
        MemberProfile profile = getMember.getMe(memberId);
        return new MemberResponse(profile.id(), profile.name(), profile.email());
    }

    @Override
    public MemberResponse updateMe(String memberId, UpdateMemberRequest body) {
        MemberProfile profile = updateMemberName.updateName(memberId, body.name());
        return new MemberResponse(profile.id(), profile.name(), profile.email());
    }
}
