package kr.moadream.member.adapter.outbound.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import kr.moadream.member.domain.SocialProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface MemberJpaRepository extends JpaRepository<MemberJpaEntity, String> {

    Optional<MemberJpaEntity> findByProviderAndProviderUserId(SocialProvider provider, String providerUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MemberJpaEntity> findForUpdateById(String id);
}
