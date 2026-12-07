package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class AccountLookupInProgressException extends ErrorResponseException {

    public AccountLookupInProgressException() {
        super(HttpStatus.CONFLICT);
        getBody().setDetail("예금주를 조회하고 있습니다. 잠시 후 다시 시도해 주세요.");
        getBody().setProperty("code", "ACCOUNT_LOOKUP_IN_PROGRESS");
    }
}
