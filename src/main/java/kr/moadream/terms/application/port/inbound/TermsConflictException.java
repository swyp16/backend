package kr.moadream.terms.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class TermsConflictException extends ErrorResponseException {

    public TermsConflictException() {
        super(HttpStatus.CONFLICT);
        getBody().setDetail("같은 종류의 약관이 동시에 등록되었습니다. 지금 버전을 확인한 뒤 다시 등록해 주세요.");
        getBody().setProperty("code", "TERMS_CONFLICT");
    }
}
