package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.moadream.funding.application.port.inbound.AccountHolderLookupView;
import kr.moadream.funding.domain.AccountHolderResult;

public record AccountHolderResponse(
        @Schema(description = "VERIFIED 확인됨, NOT_FOUND 계좌 없음(C03-E), UNAVAILABLE 조회 불가(C03-V2)")
        AccountHolderResult result,
        @Schema(description = "예금주 이름. VERIFIED일 때만 있다. 일부 계좌는 10자에서 잘려 온다", example = "홍길동")
        String holderName,
        @Schema(description = "조회 기록 ID. VERIFIED일 때만 있다. 펀딩을 열 때 보낸다", example = "V1StGXR8Z5jd")
        String lookupId) {

    static AccountHolderResponse from(AccountHolderLookupView view) {
        return new AccountHolderResponse(view.result(), view.holderName(), view.lookupId());
    }

    /** 예금주 이름은 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "AccountHolderResponse[result=" + result + ", holderName=" + (holderName == null ? "null" : "***")
                + ", lookupId=" + lookupId + "]";
    }
}
