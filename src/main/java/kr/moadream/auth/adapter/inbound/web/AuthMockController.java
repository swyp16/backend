package kr.moadream.auth.adapter.inbound.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class AuthMockController implements AuthApi {

    @Override
    public SignupResponse getSignup(HttpServletRequest request) {
        return new SignupResponse("김유나", "yuna@example.com");
    }

    @Override
    public SignupCompleteResponse signup(SignupRequest body, HttpServletRequest request, HttpServletResponse response) {
        JoinMemberUseCase.checkName(body.name());
        return new SignupCompleteResponse(LoginSession.DEFAULT_RETURN_TO);
    }

    @Override
    public void refresh(String refreshToken, HttpServletResponse response) {
    }

    @Override
    public void logout(String refreshToken, HttpServletResponse response) {
    }
}
