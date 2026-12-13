package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import kr.moadream.funding.application.port.inbound.ExtendFundingUseCase.Result;

public record ExtendFundingResponse(
        String fundingId,
        @Schema(description = "연장 전 마감일(KST)") LocalDate previousEndDate,
        @Schema(description = "새 마감일(KST). 화면에는 이 날짜 23:59, 실제 마감은 다음 날 00:00 KST다") LocalDate endDate,
        @Schema(description = "남은 연장 횟수. 0이면 더 연장할 수 없다") int remainingExtensionCount) {

    static ExtendFundingResponse from(Result result) {
        return new ExtendFundingResponse(result.fundingId(), result.previousEndDate(), result.endDate(),
                result.remainingExtensionCount());
    }
}
