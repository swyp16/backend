package kr.moadream.member.application.port.outbound;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import kr.moadream.member.domain.Member;
import kr.moadream.member.domain.SocialProvider;

public interface LoadMemberPort {

    Optional<Member> findById(String id);

    Map<String, String> findDisplayNames(Set<String> ids);

    /** 트랜잭션 끝까지 행을 잠근다. 탈퇴가 진행 중이면 끝날 때까지 기다린다. */
    Optional<Member> findBySocialAccount(SocialProvider provider, String providerUserId);

    /** 트랜잭션 끝까지 행을 잠근다. */
    Optional<Member> findByIdForUpdate(String id);
}
