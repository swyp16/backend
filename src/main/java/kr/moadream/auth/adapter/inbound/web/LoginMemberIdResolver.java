package kr.moadream.auth.adapter.inbound.web;

import java.util.List;
import kr.moadream.auth.application.port.inbound.AuthException;
import kr.moadream.common.LoginMemberId;
import org.springframework.core.MethodParameter;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** {@link LoginMemberId} 파라미터에 로그인한 회원의 ID를 넣는다. 로그인하지 않은 요청(익명)은 회원 ID로 넣지 않는다. */
@Component
class LoginMemberIdResolver implements HandlerMethodArgumentResolver, WebMvcConfigurer {

    private static final AuthenticationTrustResolver TRUST = new AuthenticationTrustResolverImpl();

    private final boolean mock;

    LoginMemberIdResolver(Environment environment) {
        this.mock = environment.matchesProfiles("mock");
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(this);
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(LoginMemberId.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        if (parameter.getParameterType() != String.class) {
            throw new IllegalStateException("@LoginMemberId 는 String 파라미터에만 쓴다: " + parameter.getExecutable());
        }
        if (mock) {
            return null;
        }
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (TRUST.isAuthenticated(authentication) && authentication.getPrincipal() instanceof String memberId) {
            return memberId;
        }
        if (parameter.getParameterAnnotation(LoginMemberId.class).required()) {
            throw AuthException.unauthorized();
        }
        return null;
    }
}
