package kr.moadream.member.application.service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import kr.moadream.member.application.port.inbound.GetMemberQuery;
import kr.moadream.member.application.port.inbound.InvalidMemberNameException;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.member.application.port.inbound.MemberNotFoundException;
import kr.moadream.member.application.port.inbound.MemberProfile;
import kr.moadream.member.application.port.inbound.UpdateMemberNameUseCase;
import kr.moadream.member.application.port.outbound.LoadMemberPort;
import kr.moadream.member.application.port.outbound.SaveMemberPort;
import kr.moadream.member.domain.Member;
import kr.moadream.member.domain.MemberName;
import kr.moadream.member.domain.SocialProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class MemberService implements JoinMemberUseCase, GetMemberQuery, LockMemberUseCase, UpdateMemberNameUseCase {

    private final LoadMemberPort loadMember;
    private final SaveMemberPort saveMember;

    MemberService(LoadMemberPort loadMember, SaveMemberPort saveMember) {
        this.loadMember = loadMember;
        this.saveMember = saveMember;
    }

    @Override
    @Transactional
    public Optional<String> findMemberId(String provider, String providerUserId) {
        return loadMember.findBySocialAccount(SocialProvider.valueOf(provider), providerUserId)
                .filter(member -> !member.isWithdrawn())
                .map(Member::id);
    }

    @Override
    @Transactional
    public String join(String provider, String providerUserId, String email, String name, Instant agreedAt) {
        SocialProvider socialProvider = SocialProvider.valueOf(provider);
        Optional<Member> existing = loadMember.findBySocialAccount(socialProvider, providerUserId);
        if (existing.isPresent()) {
            if (existing.get().isWithdrawn()) {
                throw new IllegalStateException("탈퇴한 회원에 계정이 연결되어 있다: " + existing.get().id());
            }
            return existing.get().id();
        }
        return saveMember.saveNew(Member.join(socialProvider, providerUserId, email, nameOf(name),
                agreedAt)).id();
    }

    @Override
    @Transactional
    public boolean lockActive(String memberId) {
        return loadMember.findByIdForUpdate(memberId).filter(member -> !member.isWithdrawn()).isPresent();
    }

    @Override
    public Map<String, String> displayNames(Set<String> memberIds) {
        return loadMember.findDisplayNames(memberIds);
    }

    @Override
    public String displayName(String memberId) {
        return loadMember.findById(memberId)
                .map(member -> member.name().value())
                .orElseThrow(MemberNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public MemberProfile getMe(String memberId) {
        return loadMember.findById(memberId)
                .filter(member -> !member.isWithdrawn())
                .map(member -> new MemberProfile(member.id(), member.name().value(), member.email()))
                .orElseThrow(MemberNotFoundException::new);
    }

    @Override
    @Transactional
    public MemberProfile updateName(String memberId, String name) {
        MemberName newName = nameOf(name);
        Member member = loadMember.findByIdForUpdate(memberId)
                .filter(found -> !found.isWithdrawn())
                .orElseThrow(MemberNotFoundException::new);
        saveMember.updateName(member.id(), newName);
        return new MemberProfile(member.id(), newName.value(), member.email());
    }

    private static MemberName nameOf(String name) {
        try {
            return MemberName.of(name);
        } catch (IllegalArgumentException e) {
            throw new InvalidMemberNameException(e);
        }
    }
}
