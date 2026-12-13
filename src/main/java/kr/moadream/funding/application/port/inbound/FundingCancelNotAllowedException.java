package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class FundingCancelNotAllowedException extends ErrorResponseException {

    public FundingCancelNotAllowedException() {
        super(HttpStatus.CONFLICT);
        getBody().setDetail("이미 끝난 펀딩은 취소할 수 없습니다.");
        getBody().setProperty("code", "FUNDING_CANCEL_NOT_ALLOWED");
    }
}
