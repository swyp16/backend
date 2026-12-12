package kr.moadream.support.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.support.domain.Inquiry;

record InquiryResponse(String id, Inquiry.Category category, String title, Instant createdAt, Inquiry.Status status,
        String content, String answer, Instant answeredAt) {

    static InquiryResponse from(Inquiry inquiry) {
        Inquiry.Summary summary = inquiry.summary();
        return new InquiryResponse(summary.id(), summary.category(), summary.title(), summary.createdAt(),
                summary.status(), inquiry.content(), inquiry.answer(), inquiry.answeredAt());
    }

    InquirySummaryResponse toSummary() {
        return new InquirySummaryResponse(id, category, title, createdAt, status);
    }
}
