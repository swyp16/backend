package kr.moadream.faq.domain;

import java.time.Instant;

public record Faq(String id, String question, String answer, int displayOrder, boolean visible, Instant updatedAt) {

    public static final int QUESTION_MAX_LENGTH = 50;
    public static final int ANSWER_MAX_LENGTH = 500;

    public static Faq register(String question, String answer, int displayOrder) {
        validateContent(question, answer);
        if (displayOrder < 0) {
            throw new IllegalArgumentException("표시 순서는 0 이상이어야 합니다.");
        }
        return new Faq(null, question, answer, displayOrder, true, null);
    }

    public Faq edit(String question, String answer) {
        validateContent(question, answer);
        return new Faq(id, question, answer, displayOrder, visible, updatedAt);
    }

    public Faq changeVisibility(boolean visible) {
        return new Faq(id, question, answer, displayOrder, visible, updatedAt);
    }

    private static void validateContent(String question, String answer) {
        if (question == null || question.isBlank() || answer == null || answer.isBlank()) {
            throw new IllegalArgumentException("질문과 답변을 모두 입력해 주세요.");
        }
        if (question.length() > QUESTION_MAX_LENGTH) {
            throw new IllegalArgumentException("질문은 " + QUESTION_MAX_LENGTH + "자 이하여야 합니다.");
        }
        if (answer.length() > ANSWER_MAX_LENGTH) {
            throw new IllegalArgumentException("답변은 " + ANSWER_MAX_LENGTH + "자 이하여야 합니다.");
        }
    }
}
