package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AccountHolderRequest(
        @Schema(description = "은행 코드 3자리. 은행 목록(GET /v1/fundings/banks)의 code. 저축은행은 모두 050", example = "004")
        @NotNull @Pattern(regexp = "[0-9]{3}") String bankCode,
        @Schema(description = "계좌번호. 하이픈 없이 숫자만 8~16자리", example = "12345678901234")
        @NotNull @Pattern(regexp = "[0-9]{8,16}") String accountNumber) {

    /** 계좌번호는 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "AccountHolderRequest[bankCode=" + bankCode + ", accountNumber=***]";
    }
}
