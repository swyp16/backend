package kr.moadream.common;

import java.util.Arrays;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanInstantiationException;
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
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * 모든 오류를 ProblemDetail(application/problem+json)로 내리고, code 가 없으면 HTTP 상태 이름으로 채운다.
 * 비즈니스 오류는 ErrorResponseException 을 상속해 code 를 직접 넣는다. Spring 이 만든 400 의 detail 은 고정 문구다.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Spring 이 만든 400(본문·파라미터·검증 오류)의 detail. 입력값과 내부 메시지를 되돌려주지 않는다. */
    static final String BAD_REQUEST_DETAIL = "요청 값이 올바르지 않습니다.";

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
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, BAD_REQUEST_DETAIL);
        return handleExceptionInternal(ex, body, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    // Tomcat 이 파라미터를 읽지 못하면(예: 퍼센트 인코딩이 깨진 ?q=%FF) 예외에 붙인 상태(413 등)로, 없거나 이상하면 400 으로 내린다.
    // 400 의 detail 은 handleExceptionInternal 이 고정 문구로 바꾼다. 예외 메시지에 입력값이 들어 있어 로그에 남기지 않는다.
    @ExceptionHandler(InvalidParameterException.class)
    ResponseEntity<Object> handleInvalidParameter(InvalidParameterException ex, WebRequest request) {
        HttpStatus status = HttpStatus.resolve(ex.getErrorCode());
        if (status == null || !status.isError()) {
            status = HttpStatus.BAD_REQUEST;
        }
        return handleExceptionInternal(ex, ProblemDetail.forStatus(status), new HttpHeaders(), status, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        log.error("처리하지 못한 예외", ex);
        ProblemDetail body = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        return handleExceptionInternal(ex, body, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    // 한도 초과(MaxUploadSizeExceededException)는 부모가 413 으로 내린다
    @ExceptionHandler(MultipartException.class)
    ResponseEntity<Object> handleMultipart(MultipartException ex, WebRequest request) {
        log.debug("multipart 요청을 읽지 못했다: {}", ex.getMessage());
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, BAD_REQUEST_DETAIL);
        return handleExceptionInternal(ex, body, new HttpHeaders(), HttpStatus.BAD_REQUEST, request);
    }

    // Spring 기본 오류(404, 405, 검증 실패 등)는 부모가 만든 본문에 code 를 채운다.
    // 400 은 detail 도 고정 문구로 바꾼다. 우리 비즈니스 예외(kr.moadream 패키지의 클래스)만 자기 detail 을 그대로 둔다.
    // Spring 의 ErrorResponseException 하위 예외(파라미터 검증 실패 등)도 고정 문구다.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem
                && (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
            HttpStatus status = HttpStatus.resolve(statusCode.value());
            problem.setProperty("code", status != null ? status.name() : String.valueOf(statusCode.value()));
        }
        if (response != null && response.getBody() instanceof ProblemDetail problem
                && statusCode.value() == HttpStatus.BAD_REQUEST.value()
                && !ex.getClass().getName().startsWith("kr.moadream.")) {
            problem.setDetail(BAD_REQUEST_DETAIL);
        }
        return response;
    }
}
