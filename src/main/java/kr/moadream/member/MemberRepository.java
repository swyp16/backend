package kr.moadream.member;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface MemberRepository extends JpaRepository<Member, String> {

    Optional<Member> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Member> findForUpdateById(String id);
}
