package kr.moadream.terms.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class TermsNotFoundException extends ErrorResponseException {

    public TermsNotFoundException() {
        super(HttpStatus.NOT_FOUND);
        getBody().setDetail("존재하지 않는 약관입니다.");
        getBody().setProperty("code", "TERMS_NOT_FOUND");
    }
}
