package kr.moadream.support;

public record FaqAdminResponse(String id, String question, String answer, int displayOrder, boolean visible) {
}
