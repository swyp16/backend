package kr.moadream.member.application.port.outbound;

import java.util.Optional;
import kr.moadream.member.domain.Member;
import kr.moadream.member.domain.SocialProvider;

public interface LoadMemberPort {

    Optional<Member> findById(String id);

    Optional<Member> findBySocialAccount(SocialProvider provider, String providerUserId);

    /** 트랜잭션 끝까지 행을 잠근다. */
    Optional<Member> findByIdForUpdate(String id);
}
