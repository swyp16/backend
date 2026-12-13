package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class DepositStatusChangeNotAllowedException extends ErrorResponseException {

    public DepositStatusChangeNotAllowedException() {
        super(HttpStatus.CONFLICT);
        getBody().setDetail("이 입금 상태로는 바꿀 수 없습니다.");
        getBody().setProperty("code", "DEPOSIT_STATUS_CHANGE_NOT_ALLOWED");
    }
}
