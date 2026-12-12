package kr.moadream.support.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.support.domain.Inquiry;

@Entity
@Table(name = "inquiries")
class InquiryJpaEntity extends BaseEntity {

    @Column(nullable = false, length = NanoId.LENGTH)
    private String memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Inquiry.Category category;

    @Column(nullable = false, columnDefinition = "text")
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(columnDefinition = "text")
    private String answer;

    private Instant answeredAt;

    protected InquiryJpaEntity() {
    }

    InquiryJpaEntity(String memberId, Inquiry.Category category, String title, String content) {
        this.memberId = memberId;
        this.category = category;
        this.title = title;
        this.content = content;
    }

    Inquiry.Status status() {
        return Inquiry.Status.fromAnsweredAt(answeredAt);
    }

    void registerAnswer(String answer, Instant answeredAt) {
        this.answer = answer;
        this.answeredAt = answeredAt;
    }

    Inquiry toDomain() {
        return new Inquiry(new Inquiry.Summary(getId(), category, title, getCreatedAt(), status()), content, answer,
                answeredAt);
    }
}
