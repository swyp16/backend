package kr.moadream.member.application.port.inbound;

import java.util.Optional;
import kr.moadream.member.domain.MemberName;

public interface JoinMemberUseCase {

    int NAME_MAX_LENGTH = MemberName.MAX_LENGTH;

    Optional<String> findMemberId(String provider, String providerUserId);

    /** 약관 동의를 받은 뒤에 부른다. 같은 계정이 이미 있으면 그 회원 ID를 돌려준다. */
    String join(String provider, String providerUserId, String email, String name);
}
