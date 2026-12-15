package kr.moadream.member.adapter.outbound.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import kr.moadream.member.domain.SocialProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface MemberJpaRepository extends JpaRepository<MemberJpaEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MemberJpaEntity> findForUpdateByProviderAndProviderUserId(SocialProvider provider, String providerUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MemberJpaEntity> findForUpdateById(String id);

    List<DisplayName> findByIdIn(Set<String> ids);

    record DisplayName(String id, String name) {
    }
}
