package kr.moadream.auth.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class AuthException extends ErrorResponseException {

    private AuthException(String code, String detail) {
        super(HttpStatus.UNAUTHORIZED);
        getBody().setDetail(detail);
        getBody().setProperty("code", code);
    }

    public static AuthException unauthorized() {
        return new AuthException("UNAUTHORIZED", "로그인이 필요합니다.");
    }

    public static AuthException loginRequired() {
        return new AuthException("LOGIN_REQUIRED", "로그인이 필요합니다.");
    }

    public static AuthException sessionExpired() {
        return new AuthException("SESSION_EXPIRED", "로그인이 만료되었습니다.");
    }
}
