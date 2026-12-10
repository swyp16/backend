package kr.moadream.terms.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class TermsNotReadyException extends ErrorResponseException {

    public TermsNotReadyException() {
        super(HttpStatus.SERVICE_UNAVAILABLE);
        getBody().setDetail("동의받을 약관이 아직 등록되지 않았습니다.");
        getBody().setProperty("code", "TERMS_NOT_READY");
    }
}
