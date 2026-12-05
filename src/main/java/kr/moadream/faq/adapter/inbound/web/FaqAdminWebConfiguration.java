package kr.moadream.faq.adapter.inbound.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.core.StreamReadFeature;

@Configuration(proxyBeanMethods = false)
class FaqAdminWebConfiguration implements WebMvcConfigurer {

    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        builder.configureMessageConverters(converter -> {
            if (converter instanceof JacksonJsonHttpMessageConverter jackson) {
                var strictMapper = jackson.getMapper().rebuild()
                        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                        .build();
                jackson.registerMappersForType(FaqAdminContentRequest.class,
                        mappers -> jackson.getSupportedMediaTypes().forEach(type -> mappers.put(type, strictMapper)));
                jackson.registerMappersForType(FaqAdminVisibilityRequest.class,
                        mappers -> jackson.getSupportedMediaTypes().forEach(type -> mappers.put(type, strictMapper)));
            }
        });
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new FaqAdminWriteInterceptor())
                .addPathPatterns("/v1/admin/faqs", "/v1/admin/faqs/**");
    }
}
