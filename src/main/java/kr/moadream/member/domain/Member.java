package kr.moadream.member.domain;

import java.time.Instant;

/**
 * 회원. 약관에 동의하고 이름을 정해야 만들어진다.
 */
public class Member {

    public static final MemberName WITHDRAWN_NAME = new MemberName("탈퇴한 사용자");

    private final String id;
    private final SocialProvider provider;
    private final String providerUserId;
    private final String email;
    private final MemberName name;
    private final Instant termsAgreedAt;
    private final Instant withdrawnAt;

    private Member(String id, SocialProvider provider, String providerUserId, String email, MemberName name,
            Instant termsAgreedAt, Instant withdrawnAt) {
        this.id = id;
        this.provider = provider;
        this.providerUserId = providerUserId;
        this.email = email;
        this.name = name;
        this.termsAgreedAt = termsAgreedAt;
        this.withdrawnAt = withdrawnAt;
    }

    /** 새 회원. ID는 저장할 때 정해진다. */
    public static Member join(SocialProvider provider, String providerUserId, String email, MemberName name,
            Instant termsAgreedAt) {
        return new Member(null, provider, providerUserId, email, name, termsAgreedAt, null);
    }

    public static Member restore(String id, SocialProvider provider, String providerUserId, String email,
            MemberName name, Instant termsAgreedAt, Instant withdrawnAt) {
        return new Member(id, provider, providerUserId, email, name, termsAgreedAt, withdrawnAt);
    }

    /** 탈퇴한 회원. 이름은 '탈퇴한 사용자'가 되고, 이메일과 소셜 계정 연결이 지워진다. */
    public Member withdraw(Instant now) {
        return new Member(id, provider, null, null, WITHDRAWN_NAME, termsAgreedAt, now);
    }

    public boolean isWithdrawn() {
        return withdrawnAt != null;
    }

    public String id() {
        return id;
    }

    public SocialProvider provider() {
        return provider;
    }

    public String providerUserId() {
        return providerUserId;
    }

    public String email() {
        return email;
    }

    public MemberName name() {
        return name;
    }

    public Instant termsAgreedAt() {
        return termsAgreedAt;
    }

    public Instant withdrawnAt() {
        return withdrawnAt;
    }
}
