package kr.moadream.support.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.support.domain.Inquiry;

record InquirySummaryResponse(String id, Inquiry.Category category, String title, Instant createdAt,
        Inquiry.Status status) {

    static InquirySummaryResponse from(Inquiry.Summary summary) {
        return new InquirySummaryResponse(summary.id(), summary.category(), summary.title(), summary.createdAt(),
                summary.status());
    }
}
