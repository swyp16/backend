package kr.moadream.member.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.member.domain.Member;
import kr.moadream.member.domain.MemberName;
import kr.moadream.member.domain.SocialProvider;

@Entity
@Table(name = "members")
class MemberJpaEntity extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SocialProvider provider;

    @Column(length = 255)
    private String providerUserId;

    @Column(length = 320)
    private String email;

    @Column(nullable = false, length = MemberName.MAX_LENGTH)
    private String name;

    @Column(nullable = false)
    private Instant termsAgreedAt;

    private Instant withdrawnAt;

    protected MemberJpaEntity() {
    }

    static MemberJpaEntity from(Member member) {
        MemberJpaEntity entity = new MemberJpaEntity();
        entity.provider = member.provider();
        entity.providerUserId = member.providerUserId();
        entity.email = member.email();
        entity.name = member.name().value();
        entity.termsAgreedAt = member.termsAgreedAt();
        entity.withdrawnAt = member.withdrawnAt();
        return entity;
    }

    void rename(MemberName name) {
        this.name = name.value();
    }

    void withdraw(Member member) {
        this.providerUserId = member.providerUserId();
        this.email = member.email();
        this.name = member.name().value();
        this.withdrawnAt = member.withdrawnAt();
    }

    Member toDomain() {
        return Member.restore(getId(), provider, providerUserId, email, new MemberName(name), termsAgreedAt,
                withdrawnAt);
    }
}
