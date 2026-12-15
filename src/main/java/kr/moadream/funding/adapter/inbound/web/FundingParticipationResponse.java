package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase.Receipt;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;

public record FundingParticipationResponse(String participationId, String ownerName, long notifiedAmount,
        DepositStatus depositStatus, Instant notifiedAt, boolean messageWritten) {

    static FundingParticipationResponse from(Receipt result) {
        return new FundingParticipationResponse(result.participationId(), result.ownerName(), result.notifiedAmount(),
                result.depositStatus(), result.notifiedAt(), result.messageWritten());
    }
}
