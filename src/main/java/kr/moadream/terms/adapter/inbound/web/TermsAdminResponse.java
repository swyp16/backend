package kr.moadream.terms.adapter.inbound.web;

import java.time.LocalDate;
import kr.moadream.terms.domain.Terms;

record TermsAdminResponse(String id, String type, int version, String content, LocalDate effectiveDate) {

    static TermsAdminResponse from(Terms terms) {
        return new TermsAdminResponse(terms.id(), terms.type().name(), terms.version(), terms.content(),
                terms.effectiveDate());
    }
}
