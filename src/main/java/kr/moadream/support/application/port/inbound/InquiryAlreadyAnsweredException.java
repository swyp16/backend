package kr.moadream.support.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class InquiryAlreadyAnsweredException extends ErrorResponseException {

    public InquiryAlreadyAnsweredException() {
        this("답변이 완료된 문의는 삭제할 수 없습니다.");
    }

    public static InquiryAlreadyAnsweredException duplicateAnswer() {
        return new InquiryAlreadyAnsweredException("이미 답변이 등록되었습니다.");
    }

    private InquiryAlreadyAnsweredException(String detail) {
        super(HttpStatus.CONFLICT);
        getBody().setDetail(detail);
        getBody().setProperty("code", "INQUIRY_ALREADY_ANSWERED");
    }
}
