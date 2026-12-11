package kr.moadream.common;

import io.swagger.v3.oas.annotations.Parameter;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 요청한 회원의 ID를 컨트롤러 파라미터로 받는다. 로그인한 회원이 없으면 401 {@code UNAUTHORIZED}다.
 * {@code required = false}면 로그인하지 않았을 때 null이다. mock 프로필에서는 항상 null이다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Parameter(hidden = true)
public @interface LoginMemberId {

    boolean required() default true;
}
