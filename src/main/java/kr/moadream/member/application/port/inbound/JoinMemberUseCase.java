package kr.moadream.member.application.port.inbound;

import java.time.Instant;
import java.util.Optional;
import kr.moadream.member.domain.MemberName;

public interface JoinMemberUseCase {

    int NAME_MAX_LENGTH = MemberName.MAX_LENGTH;

    /** 가입·수정에서 받는 이름 규칙으로 검사해 앞뒤 공백을 뺀 이름을 돌려준다. mock 컨트롤러가 쓴다. */
    static String checkName(String name) {
        try {
            return MemberName.of(name).value();
        } catch (IllegalArgumentException e) {
            throw new InvalidMemberNameException(e);
        }
    }

    Optional<String> findMemberId(String provider, String providerUserId);

    /** 약관 동의를 받은 뒤에 부른다. 같은 계정이 이미 있으면 그 회원 ID를 돌려준다. */
    String join(String provider, String providerUserId, String email, String name, Instant agreedAt);
}
