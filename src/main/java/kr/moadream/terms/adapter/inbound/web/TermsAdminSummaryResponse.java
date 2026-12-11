package kr.moadream.terms.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import kr.moadream.terms.application.port.inbound.ReadAdminTermsUseCase.AdminTerms;

record TermsAdminSummaryResponse(String id, String type, int version, LocalDate effectiveDate, boolean active,
        Instant createdAt) {

    static TermsAdminSummaryResponse from(AdminTerms terms) {
        return new TermsAdminSummaryResponse(terms.id(), terms.type().name(), terms.version(), terms.effectiveDate(),
                terms.active(), terms.createdAt());
    }
}
