package kr.moadream.auth;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.util.Assert;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.util.WebUtils;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    private static final String AUTHORIZATION_BASE_URI = "/v1/auth/oauth2";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final RequestMatcher PUBLIC = publicPaths();

    @Bean
    @Profile("!mock")
    SecurityFilterChain securityFilterChain(HttpSecurity http, ClientRegistrationRepository clients,
            OAuthLoginHandler loginHandler,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
        AuthenticationEntryPoint unauthorized = (request, response, exception) ->
                exceptionResolver.resolveException(request, response, null, AuthException.unauthorized());
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .logout(logout -> logout.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .addFilterAfter(rejectCrossSite(exceptionResolver), CorsFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC).permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login
                        .loginPage(AUTHORIZATION_BASE_URI)
                        .authorizationEndpoint(endpoint -> endpoint
                                .baseUri(AUTHORIZATION_BASE_URI)
                                .authorizationRequestResolver(returnToSavingResolver(clients)))
                        .redirectionEndpoint(endpoint -> endpoint.baseUri(AUTHORIZATION_BASE_URI + "/callback/*"))
                        .authorizedClientRepository(new HttpSessionOAuth2AuthorizedClientRepository())
                        .successHandler(loginHandler)
                        .failureHandler(loginHandler))
                .oauth2ResourceServer(resource -> resource
                        .bearerTokenResolver(accessTokenCookie())
                        .authenticationEntryPoint(unauthorized)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(token ->
                                UsernamePasswordAuthenticationToken.authenticated(token.getSubject(), null, List.of()))))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(unauthorized))
                .build();
    }

    @Bean
    @Profile("mock")
    SecurityFilterChain mockSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    JwtEncoder jwtEncoder(@Value("${app.auth.jwt-secret}") String secret) {
        return NimbusJwtEncoder.withSecretKey(secretKey(secret)).build();
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${app.auth.jwt-secret}") String secret, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey(secret))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        JwtTimestampValidator validator = new JwtTimestampValidator(Duration.ZERO);
        validator.setClock(clock);
        decoder.setJwtValidator(validator);
        return decoder;
    }

    private static SecretKey secretKey(String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        Assert.isTrue(bytes.length >= 32, "app.auth.jwt-secret 은 32바이트 이상이어야 한다");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    private static RequestMatcher publicPaths() {
        var path = PathPatternRequestMatcher.withDefaults();
        return new OrRequestMatcher(
                path.matcher("/actuator/health"),
                path.matcher("/error"),
                path.matcher("/swagger-ui.html"),
                path.matcher("/swagger-ui/**"),
                path.matcher("/v3/api-docs/**"),
                path.matcher(AUTHORIZATION_BASE_URI + "/**"),
                path.matcher("/v1/auth/signup"),
                path.matcher(HttpMethod.POST, "/v1/auth/refresh"),
                path.matcher(HttpMethod.POST, "/v1/auth/logout"),
                path.matcher(HttpMethod.GET, "/v1/terms/**"),
                path.matcher(HttpMethod.GET, "/v1/support/faqs"));
    }

    private static Filter rejectCrossSite(HandlerExceptionResolver exceptionResolver) {
        return (request, response, chain) -> {
            var http = (HttpServletRequest) request;
            if ("cross-site".equals(http.getHeader("Sec-Fetch-Site")) && !SAFE_METHODS.contains(http.getMethod())) {
                exceptionResolver.resolveException(http, (HttpServletResponse) response, null,
                        new ErrorResponseException(HttpStatus.FORBIDDEN));
                return;
            }
            chain.doFilter(request, response);
        };
    }

    private static BearerTokenResolver accessTokenCookie() {
        return request -> {
            if (PUBLIC.matches(request)) {
                return null;
            }
            var cookie = WebUtils.getCookie(request, AuthCookies.ACCESS);
            return cookie == null || cookie.getValue().isEmpty() ? null : cookie.getValue();
        };
    }

    private static OAuth2AuthorizationRequestResolver returnToSavingResolver(ClientRegistrationRepository clients) {
        var delegate = new DefaultOAuth2AuthorizationRequestResolver(clients, AUTHORIZATION_BASE_URI);
        return new OAuth2AuthorizationRequestResolver() {

            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
                try {
                    return saveReturnTo(request, delegate.resolve(request));
                } catch (IllegalArgumentException unknownProvider) {
                    return null;
                }
            }

            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String registrationId) {
                return saveReturnTo(request, delegate.resolve(request, registrationId));
            }
        };
    }

    private static OAuth2AuthorizationRequest saveReturnTo(HttpServletRequest request,
            OAuth2AuthorizationRequest authorizationRequest) {
        if (authorizationRequest != null) {
            LoginSession.saveReturnTo(request, request.getParameter("returnTo"));
        }
        return authorizationRequest;
    }
}
