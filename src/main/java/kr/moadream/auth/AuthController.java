package kr.moadream.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class AuthController implements AuthApi {

    private final AuthService authService;
    private final AuthCookies cookies;

    AuthController(AuthService authService, AuthCookies cookies) {
        this.authService = authService;
        this.cookies = cookies;
    }

    @Override
    public SignupResponse getSignup(HttpServletRequest request) {
        PendingSignup pending = LoginSession.pendingSignup(request).orElseThrow(AuthException::loginRequired);
        return new SignupResponse(pending.name(), pending.email());
    }

    @Override
    public SignupCompleteResponse signup(SignupRequest body, HttpServletRequest request, HttpServletResponse response) {
        PendingSignup pending = LoginSession.pendingSignup(request).orElseThrow(AuthException::loginRequired);
        TokenPair tokens = authService.signup(pending, body.name().strip());
        String returnTo = LoginSession.returnTo(request);
        LoginSession.end(request);
        cookies.write(response, tokens);
        return new SignupCompleteResponse(returnTo);
    }

    @Override
    public void refresh(String refreshToken, HttpServletResponse response) {
        try {
            cookies.write(response, authService.refresh(refreshToken));
        } catch (AuthException e) {
            cookies.clear(response);
            throw e;
        }
    }

    @Override
    public void logout(String refreshToken, HttpServletResponse response) {
        authService.logout(refreshToken);
        cookies.clear(response);
    }
}
