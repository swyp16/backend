package kr.moadream.mail.application.service;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** {@link MailDispatcher}의 {@code @Async}를 켠다. 실행기는 Boot 가 만든 것(가상 스레드)을 쓴다. */
@Configuration(proxyBeanMethods = false)
@EnableAsync
class MailAsyncConfig {
}
