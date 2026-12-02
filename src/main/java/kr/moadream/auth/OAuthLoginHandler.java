package kr.moadream.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import kr.moadream.member.MemberService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
class OAuthLoginHandler implements AuthenticationSuccessHandler, AuthenticationFailureHandler {

    private final MemberService memberService;
    private final AuthService authService;
    private final AuthCookies cookies;
    private final String frontUrl;

    OAuthLoginHandler(MemberService memberService, AuthService authService, AuthCookies cookies,
            @Value("${app.front-url}") String frontUrl) {
        this.memberService = memberService;
        this.authService = authService;
        this.cookies = cookies;
        this.frontUrl = frontUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
        PendingSignup account;
        try {
            account = PendingSignup.from(token.getAuthorizedClientRegistrationId(), token.getPrincipal().getAttributes());
        } catch (IllegalArgumentException e) {
            redirectToLoginError(request, response);
            return;
        }
        Optional<String> memberId = memberService.findIdBySocialAccount(account.provider(), account.providerUserId());
        if (memberId.isEmpty()) {
            LoginSession.startSignup(request, account);
            response.sendRedirect(frontUrl + "/signup");
            return;
        }
        String returnTo = LoginSession.returnTo(request);
        LoginSession.end(request);
        cookies.write(response, authService.login(memberId.get()));
        response.sendRedirect(frontUrl + returnTo);
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        redirectToLoginError(request, response);
    }

    private void redirectToLoginError(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String uri = request.getRequestURI();
        String provider = uri.substring(uri.lastIndexOf('/') + 1);
        String returnTo = LoginSession.returnTo(request);
        LoginSession.end(request);
        response.sendRedirect(UriComponentsBuilder.fromUriString(frontUrl)
                .path("/login")
                .queryParam("error", provider)
                .queryParam("returnTo", returnTo)
                .encode()
                .toUriString());
    }
}
