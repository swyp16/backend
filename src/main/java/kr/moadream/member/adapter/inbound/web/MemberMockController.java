package kr.moadream.member.adapter.inbound.web;

import kr.moadream.member.application.port.inbound.InvalidMemberNameException;
import kr.moadream.member.domain.MemberName;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class MemberMockController implements MemberApi {

    @Override
    public MemberResponse getMe(String memberId) {
        return new MemberResponse("Mock0Member1", "김유나", "yuna@example.com");
    }

    @Override
    public MemberResponse updateMe(String memberId, UpdateMemberRequest body) {
        try {
            return new MemberResponse("Mock0Member1", MemberName.of(body.name()).value(), "yuna@example.com");
        } catch (IllegalArgumentException e) {
            throw new InvalidMemberNameException(e);
        }
    }
}
