package kr.moadream.auth.adapter.inbound.web;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import kr.moadream.auth.application.port.inbound.SessionUseCase;
import kr.moadream.auth.application.port.inbound.TokenPair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
class AuthCookies {

    static final String ACCESS = "AT";
    static final String REFRESH = "RT";
    static final String REFRESH_PATH = "/v1/auth";

    private final boolean secure;

    AuthCookies(@Value("${app.auth.cookie-secure}") boolean secure) {
        this.secure = secure;
    }

    void write(HttpServletResponse response, TokenPair tokens) {
        add(response, ACCESS, tokens.accessToken(), "/", SessionUseCase.ACCESS_TTL);
        add(response, REFRESH, tokens.refreshToken(), REFRESH_PATH, SessionUseCase.REFRESH_TTL);
    }

    void clear(HttpServletResponse response) {
        add(response, ACCESS, "", "/", Duration.ZERO);
        add(response, REFRESH, "", REFRESH_PATH, Duration.ZERO);
    }

    private void add(HttpServletResponse response, String name, String value, String path, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .path(path)
                .maxAge(maxAge)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
