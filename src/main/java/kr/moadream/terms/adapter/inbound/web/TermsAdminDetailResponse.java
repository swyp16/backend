package kr.moadream.terms.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import kr.moadream.terms.application.port.inbound.ReadAdminTermsUseCase.AdminTerms;

record TermsAdminDetailResponse(String id, String type, int version, String content, LocalDate effectiveDate,
        boolean active, Instant createdAt) {

    static TermsAdminDetailResponse from(AdminTerms terms) {
        return new TermsAdminDetailResponse(terms.id(), terms.type().name(), terms.version(), terms.content(),
                terms.effectiveDate(), terms.active(), terms.createdAt());
    }
}
