package kr.moadream.terms.adapter.inbound.web;

import java.time.LocalDate;
import kr.moadream.terms.domain.Terms;

record TermsResponse(String type, String title, String content, LocalDate effectiveDate) {

    static TermsResponse from(Terms terms) {
        return new TermsResponse(terms.type().name(), terms.type().title(), terms.content(), terms.effectiveDate());
    }
}
