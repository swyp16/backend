package kr.moadream.member.adapter.outbound.persistence;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import kr.moadream.member.adapter.outbound.persistence.MemberJpaRepository.DisplayName;
import kr.moadream.member.application.port.outbound.LoadMemberPort;
import kr.moadream.member.application.port.outbound.SaveMemberPort;
import kr.moadream.member.domain.Member;
import kr.moadream.member.domain.MemberName;
import kr.moadream.member.domain.SocialProvider;
import org.springframework.stereotype.Component;

@Component
class MemberPersistenceAdapter implements LoadMemberPort, SaveMemberPort {

    private final MemberJpaRepository members;

    MemberPersistenceAdapter(MemberJpaRepository members) {
        this.members = members;
    }

    @Override
    public Optional<Member> findById(String id) {
        return members.findById(id).map(MemberJpaEntity::toDomain);
    }

    @Override
    public Map<String, String> findDisplayNames(Set<String> ids) {
        return members.findByIdIn(ids).stream().collect(Collectors.toMap(DisplayName::id, DisplayName::name));
    }

    @Override
    public Optional<Member> findBySocialAccount(SocialProvider provider, String providerUserId) {
        return members.findForUpdateByProviderAndProviderUserId(provider, providerUserId).map(MemberJpaEntity::toDomain);
    }

    @Override
    public Optional<Member> findByIdForUpdate(String id) {
        return members.findForUpdateById(id).map(MemberJpaEntity::toDomain);
    }

    @Override
    public Member saveNew(Member member) {
        return members.save(MemberJpaEntity.from(member)).toDomain();
    }

    @Override
    public void updateName(String id, MemberName name) {
        members.findById(id).orElseThrow().rename(name);
    }

    @Override
    public void saveWithdrawal(Member member) {
        members.findById(member.id()).orElseThrow().withdraw(member);
    }
}
