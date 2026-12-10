package kr.moadream.common;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/**
 * 없는 리소스와 다른 회원의 리소스에 똑같이 던지는 404(code NOT_FOUND).
 * 응답 본문이 늘 같도록 인자를 받지 않는다.
 */
public final class NotFoundException extends ErrorResponseException {

    public NotFoundException() {
        super(HttpStatus.NOT_FOUND);
        getBody().setDetail("리소스를 찾을 수 없습니다.");
        getBody().setProperty("code", "NOT_FOUND");
    }
}
