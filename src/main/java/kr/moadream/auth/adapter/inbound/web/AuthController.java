package kr.moadream.auth.adapter.inbound.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.moadream.auth.application.port.inbound.AuthException;
import kr.moadream.auth.application.port.inbound.SessionUseCase;
import kr.moadream.auth.application.port.inbound.SignupUseCase;
import kr.moadream.auth.application.port.inbound.SocialProfile;
import kr.moadream.auth.application.port.inbound.TokenPair;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class AuthController implements AuthApi {

    private final SignupUseCase signup;
    private final SessionUseCase sessions;
    private final AuthCookies cookies;

    AuthController(SignupUseCase signup, SessionUseCase sessions, AuthCookies cookies) {
        this.signup = signup;
        this.sessions = sessions;
        this.cookies = cookies;
    }

    @Override
    public SignupResponse getSignup(HttpServletRequest request) {
        SocialProfile pending = LoginSession.pendingSignup(request).orElseThrow(AuthException::loginRequired);
        return new SignupResponse(pending.name(), pending.email());
    }

    @Override
    public SignupCompleteResponse signup(SignupRequest body, HttpServletRequest request, HttpServletResponse response) {
        SocialProfile pending = LoginSession.pendingSignup(request).orElseThrow(AuthException::loginRequired);
        TokenPair tokens = signup.signup(pending, body.name().strip());
        String returnTo = LoginSession.returnTo(request);
        LoginSession.end(request);
        cookies.write(response, tokens);
        return new SignupCompleteResponse(returnTo);
    }

    @Override
    public void refresh(String refreshToken, HttpServletResponse response) {
        try {
            cookies.write(response, sessions.refresh(refreshToken));
        } catch (AuthException e) {
            cookies.clear(response);
            throw e;
        }
    }

    @Override
    public void logout(String refreshToken, HttpServletResponse response) {
        sessions.logout(refreshToken);
        cookies.clear(response);
    }
}
