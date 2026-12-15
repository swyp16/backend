package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase.AmountLimit;

public record FundingAmountLimitResponse(String fundingId, String recipientName, long availableAmount) {

    static FundingAmountLimitResponse from(AmountLimit result) {
        return new FundingAmountLimitResponse(result.fundingId(), result.recipientName(), result.availableAmount());
    }
}
