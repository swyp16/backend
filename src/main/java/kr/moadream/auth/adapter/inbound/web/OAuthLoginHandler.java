package kr.moadream.auth.adapter.inbound.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import kr.moadream.auth.application.port.inbound.SocialLoginUseCase;
import kr.moadream.auth.application.port.inbound.SocialProfile;
import kr.moadream.auth.application.port.inbound.TokenPair;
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

    private final SocialLoginUseCase socialLogin;
    private final AuthCookies cookies;
    private final String frontUrl;

    OAuthLoginHandler(SocialLoginUseCase socialLogin, AuthCookies cookies,
            @Value("${app.front-url}") String frontUrl) {
        this.socialLogin = socialLogin;
        this.cookies = cookies;
        this.frontUrl = frontUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException {
        OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
        SocialProfile profile;
        try {
            profile = SocialAttributes.parse(token.getAuthorizedClientRegistrationId(),
                    token.getPrincipal().getAttributes());
        } catch (IllegalArgumentException e) {
            redirectToLoginError(request, response);
            return;
        }
        Optional<TokenPair> tokens = socialLogin.login(profile);
        if (tokens.isEmpty()) {
            LoginSession.startSignup(request, profile);
            response.sendRedirect(frontUrl + "/signup");
            return;
        }
        String returnTo = LoginSession.returnTo(request);
        LoginSession.end(request);
        cookies.write(response, tokens.get());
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
                .queryParam("error", "{provider}")
                .queryParam("returnTo", "{returnTo}")
                .encode()
                .buildAndExpand(Map.of("provider", provider, "returnTo", returnTo))
                .toUriString());
    }
}
