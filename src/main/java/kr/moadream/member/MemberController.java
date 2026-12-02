package kr.moadream.member;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class MemberController implements MemberApi {

    private final MemberService memberService;

    MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @Override
    public MemberResponse getMe(String memberId) {
        return memberService.getMe(memberId);
    }
}
