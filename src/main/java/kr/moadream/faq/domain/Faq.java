package kr.moadream.faq.domain;

public record Faq(String id, String question, String answer, int displayOrder, boolean visible) {
}
