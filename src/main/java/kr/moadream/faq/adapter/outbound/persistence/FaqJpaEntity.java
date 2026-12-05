package kr.moadream.faq.adapter.outbound.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kr.moadream.common.persistence.BaseEntity;
import kr.moadream.faq.domain.Faq;

@Entity
@Table(name = "faqs")
class FaqJpaEntity extends BaseEntity {

    @Column(nullable = false, length = Faq.QUESTION_MAX_LENGTH)
    private String question;

    @Column(nullable = false, length = Faq.ANSWER_MAX_LENGTH)
    private String answer;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean visible;

    protected FaqJpaEntity() {
    }

    FaqJpaEntity(Faq faq) {
        displayOrder = faq.displayOrder();
        apply(faq);
    }

    void apply(Faq faq) {
        question = faq.question();
        answer = faq.answer();
        visible = faq.visible();
    }

    int displayOrder() {
        return displayOrder;
    }

    Faq toDomain() {
        return new Faq(getId(), question, answer, displayOrder, visible, getUpdatedAt());
    }
}
