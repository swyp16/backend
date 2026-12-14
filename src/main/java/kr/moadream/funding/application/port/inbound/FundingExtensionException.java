package kr.moadream.funding.application.port.inbound;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class FundingExtensionException extends ErrorResponseException {

    private FundingExtensionException(String code, String detail) {
        super(HttpStatus.CONFLICT);
        getBody().setProperty("code", code);
        getBody().setDetail(detail);
    }

    public static FundingExtensionException notAllowed() {
        return new FundingExtensionException("FUNDING_EXTEND_NOT_ALLOWED", "지금은 기간을 연장할 수 없는 펀딩입니다.");
    }

    public static FundingExtensionException limitExceeded() {
        return new FundingExtensionException("FUNDING_EXTEND_LIMIT_EXCEEDED", "기간 연장 횟수를 모두 사용했습니다.");
    }

    public static FundingExtensionException periodExceeded() {
        return new FundingExtensionException("FUNDING_EXTEND_PERIOD_EXCEEDED", "최대 기간을 넘겨 연장할 수 없습니다.");
    }
}
