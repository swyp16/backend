package kr.moadream.support.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class InquiryAlreadyAnsweredException extends ErrorResponseException {

    public InquiryAlreadyAnsweredException() {
        super(HttpStatus.CONFLICT);
        getBody().setDetail("답변이 완료된 문의는 삭제할 수 없습니다.");
        getBody().setProperty("code", "INQUIRY_ALREADY_ANSWERED");
    }
}
