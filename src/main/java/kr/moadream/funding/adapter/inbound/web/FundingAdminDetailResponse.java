package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Detail;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

record FundingAdminDetailResponse(String id, FundingType type, FundingStatus status, String recipientName,
        String ownerId, long goalAmount, LocalDate endDate, Instant openedAt, int extensionCount,
        Instant canceledAt, String participationCode, String bankCode, String maskedAccountNumber,
        String maskedHolderName, List<Item> items) {

    record Item(String name, long price, String storeName, String url) {
    }

    static FundingAdminDetailResponse from(Detail detail) {
        var funding = detail.funding();
        return new FundingAdminDetailResponse(funding.id(), funding.type(), funding.status(),
                funding.recipientName(), funding.ownerId(), funding.goalAmount(), funding.endDate(),
                funding.openedAt(), detail.extensionCount(), detail.canceledAt(), detail.participationCode(),
                detail.bankCode(), detail.maskedAccountNumber(), detail.maskedHolderName(),
                detail.items().stream()
                        .map(item -> new Item(item.name(), item.price(), item.storeName(), item.url())).toList());
    }
}
