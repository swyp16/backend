package kr.moadream.terms.application.port.outbound;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.terms.domain.Terms;
import kr.moadream.terms.domain.TermsType;

public interface TermsPort {

    List<Terms> findActive();

    boolean hasAgreed(String memberId, String termsId);

    void saveAgreement(String memberId, String termsId, Instant agreedAt);

    /** 지금 버전을 내리고 다음 버전을 지금 버전으로 넣는다. 제약 위반은 DataIntegrityViolationException. */
    Terms insertNextActive(TermsType type, String content, LocalDate effectiveDate);
}
