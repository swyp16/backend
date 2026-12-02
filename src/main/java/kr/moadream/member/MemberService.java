package kr.moadream.member;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MemberService {

    public static final int NAME_MAX_LENGTH = 20;

    private final MemberRepository members;
    private final Clock clock;

    MemberService(MemberRepository members, Clock clock) {
        this.members = members;
        this.clock = clock;
    }

    public Optional<String> findIdBySocialAccount(SocialProvider provider, String providerUserId) {
        return members.findByProviderAndProviderUserId(provider, providerUserId).map(Member::getId);
    }

    /** 약관 동의를 받은 뒤에 부른다. 같은 계정이 이미 있으면 그 회원 ID를 돌려준다. */
    @Transactional
    public String join(SocialProvider provider, String providerUserId, String email, String name) {
        return members.findByProviderAndProviderUserId(provider, providerUserId)
                .orElseGet(() -> members.save(new Member(provider, providerUserId, email, name, Instant.now(clock))))
                .getId();
    }

    /** 회원 행을 트랜잭션 끝까지 잠그고, 활동 중인 회원인지 돌려준다. */
    @Transactional
    public boolean lockActive(String memberId) {
        return members.findForUpdateById(memberId).filter(member -> !member.isWithdrawn()).isPresent();
    }

    MemberResponse getMe(String memberId) {
        Member member = members.findById(memberId).orElseThrow(MemberNotFoundException::new);
        return new MemberResponse(member.getId(), member.getName(), member.getEmail());
    }
}
