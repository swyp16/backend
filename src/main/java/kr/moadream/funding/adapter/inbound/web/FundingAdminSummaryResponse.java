package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Summary;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

record FundingAdminSummaryResponse(String id, FundingType type, FundingStatus status, String recipientName,
        String ownerId, long goalAmount, LocalDate endDate, Instant openedAt) {

    static FundingAdminSummaryResponse from(Summary funding) {
        return new FundingAdminSummaryResponse(funding.id(), funding.type(), funding.status(),
                funding.recipientName(), funding.ownerId(), funding.goalAmount(), funding.endDate(),
                funding.openedAt());
    }
}
