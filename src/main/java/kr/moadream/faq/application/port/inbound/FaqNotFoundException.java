package kr.moadream.faq.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class FaqNotFoundException extends ErrorResponseException {

    public FaqNotFoundException() {
        super(HttpStatus.NOT_FOUND);
        getBody().setDetail("FAQ를 찾을 수 없습니다.");
        getBody().setProperty("code", "FAQ_NOT_FOUND");
    }
}
