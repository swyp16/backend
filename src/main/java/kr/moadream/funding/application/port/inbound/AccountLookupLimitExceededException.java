package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class AccountLookupLimitExceededException extends ErrorResponseException {

    public AccountLookupLimitExceededException() {
        super(HttpStatus.TOO_MANY_REQUESTS);
        getBody().setDetail("예금주 조회는 하루 5회까지 할 수 있습니다. 내일 다시 시도해 주세요.");
        getBody().setProperty("code", "ACCOUNT_LOOKUP_LIMIT_EXCEEDED");
    }
}
