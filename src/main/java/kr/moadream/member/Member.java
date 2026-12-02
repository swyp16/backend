package kr.moadream.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.common.persistence.BaseEntity;

@Entity
@Table(name = "members")
class Member extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SocialProvider provider;

    @Column(length = 100)
    private String providerUserId;

    @Column(length = 320)
    private String email;

    @Column(nullable = false, length = MemberService.NAME_MAX_LENGTH)
    private String name;

    @Column(nullable = false)
    private Instant termsAgreedAt;

    private Instant withdrawnAt;

    protected Member() {
    }

    Member(SocialProvider provider, String providerUserId, String email, String name, Instant termsAgreedAt) {
        this.provider = provider;
        this.providerUserId = providerUserId;
        this.email = email;
        this.name = name;
        this.termsAgreedAt = termsAgreedAt;
    }

    String getEmail() {
        return email;
    }

    String getName() {
        return name;
    }

    boolean isWithdrawn() {
        return withdrawnAt != null;
    }
}
