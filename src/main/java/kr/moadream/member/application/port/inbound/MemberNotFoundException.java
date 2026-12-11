package kr.moadream.member.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class MemberNotFoundException extends ErrorResponseException {

    public MemberNotFoundException() {
        super(HttpStatus.NOT_FOUND);
        getBody().setDetail("회원을 찾을 수 없습니다.");
        getBody().setProperty("code", "MEMBER_NOT_FOUND");
    }
}
