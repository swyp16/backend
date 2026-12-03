package kr.moadream.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 다른 Origin(프론트)에서 부르는 것은 {@code app.cors.allowed-origins}(환경변수 {@code APP_CORS_ALLOWED_ORIGINS})에 넣은
 * Origin만 허용한다. 쉼표로 여러 개를 넣고, {@code https://*.example.com}처럼 {@code *} 패턴을 쓸 수 있다. 비우면 허용하지 않는다.
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfig implements WebMvcConfigurer {

    private final String allowedOrigins;

    CorsConfig(@Value("${app.cors.allowed-origins:}") String allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 빈 문자열도 그대로 넘긴다. 넘기지 않으면 모든 Origin이 허용된다.
        registry.addMapping("/**").allowedOriginPatterns(allowedOrigins).allowedMethods("*").allowCredentials(true);
    }
}
