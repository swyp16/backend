package kr.moadream.support.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class InquiryNotFoundException extends ErrorResponseException {

    public InquiryNotFoundException() {
        super(HttpStatus.NOT_FOUND);
        getBody().setDetail("문의를 찾을 수 없습니다.");
        getBody().setProperty("code", "INQUIRY_NOT_FOUND");
    }
}
