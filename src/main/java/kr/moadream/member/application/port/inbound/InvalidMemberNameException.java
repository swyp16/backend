package kr.moadream.member.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class InvalidMemberNameException extends ErrorResponseException {

    public InvalidMemberNameException(Throwable cause) {
        super(HttpStatus.BAD_REQUEST, cause);
        getBody().setDetail("쓸 수 없는 이름입니다.");
        getBody().setProperty("code", "BAD_REQUEST");
    }
}
