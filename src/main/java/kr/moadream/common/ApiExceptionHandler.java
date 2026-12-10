package kr.moadream.common;

import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanInstantiationException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 오류를 ProblemDetail(application/problem+json)로 내리고, code 가 없으면 HTTP 상태 이름으로 채운다.
 * 비즈니스 오류는 ErrorResponseException 을 상속해 code 를 직접 넣는다.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    // 핸들러 메서드 파라미터를 생성자로 바인딩하다 생성자가 값을 거절하면(예: PageQuery 범위 검사) 400 이다.
    // 그 밖의 생성 실패는 서버 버그라 500 이다. 입력값은 응답에 내리지 않는다.
    @ExceptionHandler(BeanInstantiationException.class)
    ResponseEntity<Object> handleRejectedBinding(BeanInstantiationException ex, WebRequest request) {
        boolean bindingParameter = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE,
                RequestAttributes.SCOPE_REQUEST) instanceof HandlerMethod handler
                && Arrays.stream(handler.getMethodParameters())
                        .anyMatch(parameter -> parameter.getParameterType().equals(ex.getBeanClass()));
        if (!bindingParameter || !(ex.getCause() instanceof IllegalArgumentException)) {
            return handleUnexpected(ex, request);
        }
        log.debug("요청 파라미터 바인딩 거절: {}", ex.getBeanClass().getName());
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다.");
        return handleExceptionInternal(ex, body, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        log.error("처리하지 못한 예외", ex);
        ProblemDetail body = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        return handleExceptionInternal(ex, body, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    // Spring 기본 오류(404, 405, 검증 실패 등)는 부모가 만든 본문에 code 를 채운다.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem
                && (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
            HttpStatus status = HttpStatus.resolve(statusCode.value());
            problem.setProperty("code", status != null ? status.name() : String.valueOf(statusCode.value()));
        }
        return response;
    }

    // 쿼리·경로 파라미터 변환 실패(시각 형식, enum 이름 등). 기본 detail 은 입력값을 되돌려주므로 고정 문구로 바꾼다.
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "요청 값의 형식이 올바르지 않습니다.");
        return handleExceptionInternal(ex, body, headers, status, request);
    }
}
