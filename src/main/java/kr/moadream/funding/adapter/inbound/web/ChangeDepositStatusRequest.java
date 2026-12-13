package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChangeDepositStatusRequest(
        @Schema(description = "바꿀 입금 상태. CONFIRMED(확인 완료) 또는 UNPAID(미입금)")
        @NotNull Decision depositStatus) {

    /** 개설자가 고를 수 있는 입금 상태. 이름은 DepositStatus 와 같다. */
    public enum Decision {
        CONFIRMED,
        UNPAID
    }
}
