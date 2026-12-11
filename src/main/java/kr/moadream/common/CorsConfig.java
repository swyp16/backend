package kr.moadream.common;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * 다른 Origin(프론트)에서 부르는 것은 {@code app.cors.allowed-origins}(환경변수 {@code APP_CORS_ALLOWED_ORIGINS})에 넣은
 * Origin만 허용한다. 쉼표로 여러 개를 넣고, {@code https://*.example.com}처럼 {@code *} 패턴을 쓸 수 있다. 비우면 허용하지 않는다.
 * 보안 필터 체인이 이 설정을 쓰므로 로그인 실패(401) 같은 응답에도 헤더가 붙는다.
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfig {

    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:}") String allowedOrigins) {
        var cors = new CorsConfiguration();
        cors.setAllowedOriginPatterns(List.of(allowedOrigins.strip()));
        cors.setAllowedMethods(List.of(CorsConfiguration.ALL));
        cors.setAllowedHeaders(List.of(CorsConfiguration.ALL));
        cors.setAllowCredentials(true);
        cors.setMaxAge(1800L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
