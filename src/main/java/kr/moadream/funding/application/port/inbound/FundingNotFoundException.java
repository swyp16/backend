package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/**
 * 관리자 API 전용이다. 회원이 부르는 API는 없는 펀딩과 다른 회원의 펀딩을 구분하지 않도록
 * {@code kr.moadream.common.NotFoundException}을 쓴다(코딩 규칙의 다른 회원의 리소스).
 */
public class FundingNotFoundException extends ErrorResponseException {

    public FundingNotFoundException() {
        super(HttpStatus.NOT_FOUND);
        getBody().setDetail("펀딩을 찾을 수 없습니다.");
        getBody().setProperty("code", "FUNDING_NOT_FOUND");
    }
}
