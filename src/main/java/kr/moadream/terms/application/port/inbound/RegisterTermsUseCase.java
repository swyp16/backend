package kr.moadream.terms.application.port.inbound;

import java.time.LocalDate;
import kr.moadream.terms.domain.Terms;
import kr.moadream.terms.domain.TermsType;

public interface RegisterTermsUseCase {

    /** 원문 최대 길이(글자 수). */
    int CONTENT_MAX_LENGTH = 50_000;

    /**
     * 종류의 다음 버전으로 등록하고 바로 지금 버전으로 만든다. 이전 버전은 같은 트랜잭션에서 내려간다.
     * 같은 종류를 동시에 등록하면 한쪽은 {@link TermsConflictException}.
     */
    Terms register(TermsType type, String content, LocalDate effectiveDate);
}
