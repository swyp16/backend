package kr.moadream.member.adapter.inbound.web;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class MemberMockController implements MemberApi {

    @Override
    public MemberResponse getMe(String memberId) {
        return new MemberResponse("Mock0Member1", "김유나", "yuna@example.com");
    }
}
