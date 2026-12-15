package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.FundingParticipationUseCase.TransferGuide;

public record FundingTransferGuideResponse(String bankCode, String bankName, String accountNumber,
        String holderName, long amount) {

    static FundingTransferGuideResponse from(TransferGuide result) {
        return new FundingTransferGuideResponse(result.bankCode(), result.bankName(), result.accountNumber(),
                result.holderName(), result.amount());
    }

    @Override
    public String toString() {
        return "FundingTransferGuideResponse[bankCode=" + bankCode
                + ", accountNumber=***, holderName=***, amount=" + amount + "]";
    }
}
