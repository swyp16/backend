package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class BankNotSupportedException extends ErrorResponseException {

    public BankNotSupportedException() {
        super(HttpStatus.BAD_REQUEST);
        getBody().setDetail("지원하지 않는 은행입니다.");
        getBody().setProperty("code", "BANK_NOT_SUPPORTED");
    }
}
