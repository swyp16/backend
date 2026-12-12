package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Result;

public record OpenFundingResponse(String fundingId, String shareLink, String participationCode, String recipientName) {

    static OpenFundingResponse from(Result result) {
        return new OpenFundingResponse(result.fundingId(), "/f/" + result.fundingId(), result.participationCode(),
                result.recipientName());
    }
}
