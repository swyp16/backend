package kr.moadream.funding.application.port.inbound;

import java.time.Instant;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;

public interface FundingParticipationUseCase {

    AmountLimit amountLimit(String memberId, String fundingId);

    TransferGuide transferGuide(String memberId, String fundingId, long amount);

    Receipt notifyTransfer(String memberId, String fundingId, long amount, String message);

    record AmountLimit(String fundingId, String recipientName, long availableAmount) {
    }

    record TransferGuide(String bankCode, String bankName, String accountNumber, String holderName, long amount) {

        @Override
        public String toString() {
            return "TransferGuide[bankCode=" + bankCode + ", accountNumber=***, holderName=***, amount=" + amount + "]";
        }
    }

    record Receipt(String participationId, String ownerName, long notifiedAmount, DepositStatus depositStatus,
            Instant notifiedAt, boolean messageWritten) {
    }
}
