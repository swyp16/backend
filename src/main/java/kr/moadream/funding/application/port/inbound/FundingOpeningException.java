package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class FundingOpeningException extends ErrorResponseException {

    private FundingOpeningException(HttpStatus status, String code, String detail) {
        super(status);
        getBody().setProperty("code", code);
        getBody().setDetail(detail);
    }

    public static FundingOpeningException invalid() {
        return new FundingOpeningException(HttpStatus.BAD_REQUEST, "FUNDING_OPEN_INVALID",
                "펀딩 개설에 필요한 입력을 확인해 주세요.");
    }

    public static FundingOpeningException lookupUnavailable() {
        return new FundingOpeningException(HttpStatus.CONFLICT, "FUNDING_LOOKUP_UNAVAILABLE",
                "사용할 수 없는 예금주 확인 기록입니다.");
    }

    public static FundingOpeningException failed() {
        return new FundingOpeningException(HttpStatus.INTERNAL_SERVER_ERROR, "FUNDING_OPEN_FAILED",
                "펀딩 개설에 실패했습니다. 다시 시도해 주세요.");
    }
}
