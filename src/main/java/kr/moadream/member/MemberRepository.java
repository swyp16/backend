package kr.moadream.member;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface MemberRepository extends JpaRepository<Member, String> {

    Optional<Member> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);
}
