package kr.moadream.support.domain;

import java.time.Instant;

public record Inquiry(Summary summary, String content, String answer, Instant answeredAt) {

    public enum Category {
        FUNDING, TRANSFER, ACCOUNT, SERVICE_ERROR, OTHER
    }

    public enum Status {
        WAITING, ANSWERED;

        public static Status fromAnsweredAt(Instant answeredAt) {
            return answeredAt == null ? WAITING : ANSWERED;
        }
    }

    public record Summary(String id, Category category, String title, Instant createdAt, Status status) {
    }
}
