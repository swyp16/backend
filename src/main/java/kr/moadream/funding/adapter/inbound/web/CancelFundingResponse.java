package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import kr.moadream.funding.application.port.inbound.CancelFundingUseCase.Result;
import kr.moadream.funding.domain.FundingStatus;

public record CancelFundingResponse(
        String fundingId,
        @Schema(description = "항상 CANCELED") FundingStatus status,
        @Schema(description = "취소한 시각. 다시 불러도 처음 취소한 시각이다") Instant canceledAt) {

    static CancelFundingResponse from(Result result) {
        return new CancelFundingResponse(result.fundingId(), FundingStatus.CANCELED, result.canceledAt());
    }
}
