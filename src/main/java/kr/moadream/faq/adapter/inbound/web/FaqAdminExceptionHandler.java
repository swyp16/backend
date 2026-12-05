package kr.moadream.faq.adapter.inbound.web;

import kr.moadream.faq.application.port.inbound.FaqNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = {FaqAdminController.class, FaqAdminMockController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
class FaqAdminExceptionHandler {

    @ExceptionHandler(FaqNotFoundException.class)
    ProblemDetail notFound(FaqNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setProperty("code", "FAQ_NOT_FOUND");
        return problem;
    }
}
