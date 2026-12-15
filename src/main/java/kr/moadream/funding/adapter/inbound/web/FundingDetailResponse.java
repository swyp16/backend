package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery.Detail;
import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery.MyParticipation;
import kr.moadream.funding.application.port.inbound.GetFundingDetailQuery.Product;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

public record FundingDetailResponse(
        String fundingId, String fundingName, FundingType type, String recipientName, String ownerName,
        FundingRole role, LocalDate endDate, long daysLeft, FundingStatus status, Instant canceledAt,
        List<ItemResponse> items, int itemCount, long itemTotalAmount, long goalAmount, long confirmedAmount,
        long pendingAmount, long availableAmount, long shortfallAmount, long achievementRate,
        int participantCount, List<String> participantNames, MyParticipationResponse myParticipation,
        boolean canParticipate, boolean canWriteMessage, boolean canDeleteMessage) {

    static FundingDetailResponse from(Detail detail) {
        List<ItemResponse> items = detail.items().stream().map(ItemResponse::from).toList();
        return new FundingDetailResponse(detail.fundingId(), detail.fundingName(), detail.type(), detail.recipientName(),
                detail.ownerName(), detail.role(), detail.endDate(), detail.daysLeft(), detail.status(), detail.canceledAt(),
                items, items.size(), detail.itemTotalAmount(), detail.goalAmount(), detail.confirmedAmount(),
                detail.pendingAmount(), detail.availableAmount(), detail.shortfallAmount(), detail.achievementRate(),
                detail.participantCount(), detail.participantNames(), MyParticipationResponse.from(detail.myParticipation()),
                detail.canParticipate(), detail.canWriteMessage(), detail.canDeleteMessage());
    }

    public record ItemResponse(String name, long price, String storeName, String url, String imageUrl) {

        static ItemResponse from(Product item) {
            return new ItemResponse(item.name(), item.price(), item.storeName(), item.url(), item.imageUrl());
        }
    }

    public record MyParticipationResponse(String participationId, long notifiedAmount, DepositStatus depositStatus,
            Instant notifiedAt, Instant participatedAt, String message) {

        static MyParticipationResponse from(MyParticipation mine) {
            return mine == null ? null : new MyParticipationResponse(mine.participationId(), mine.notifiedAmount(),
                    mine.depositStatus(), mine.notifiedAt(), mine.participatedAt(), mine.message());
        }
    }
}
