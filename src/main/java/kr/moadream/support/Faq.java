package kr.moadream.support;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import kr.moadream.common.persistence.BaseEntity;

@Entity
@Table(name = "faqs")
class Faq extends BaseEntity {

    @Column(nullable = false, columnDefinition = "text")
    private String question;

    @Column(nullable = false, columnDefinition = "text")
    private String answer;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean visible = true;

    protected Faq() {
    }

    String getQuestion() {
        return question;
    }

    String getAnswer() {
        return answer;
    }

    int getDisplayOrder() {
        return displayOrder;
    }

    boolean isVisible() {
        return visible;
    }

    void updateContent(String question, String answer) {
        this.question = question;
        this.answer = answer;
    }

    void hide() {
        visible = false;
    }
}
