package kr.moadream.terms.domain;

import java.time.LocalDate;

public record Terms(String id, TermsType type, int version, String content, LocalDate effectiveDate) {
}
