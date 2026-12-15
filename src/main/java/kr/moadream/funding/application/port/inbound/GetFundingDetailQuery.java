package kr.moadream.funding.application.port.inbound;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

public interface GetFundingDetailQuery {

    Detail get(String memberId, String fundingId);

    record Detail(String fundingId, String fundingName, FundingType type, String recipientName, String ownerName,
            FundingRole role, LocalDate endDate, long daysLeft, FundingStatus status, Instant canceledAt,
            List<Product> items, long itemTotalAmount, long goalAmount, long confirmedAmount,
            long pendingAmount, long availableAmount, long shortfallAmount, long achievementRate,
            int participantCount, List<String> participantNames, MyParticipation myParticipation,
            boolean canParticipate, boolean canWriteMessage, boolean canDeleteMessage) {
    }

    record Product(String name, long price, String storeName, String url, String imageUrl) {
    }

    record MyParticipation(String participationId, long notifiedAmount, DepositStatus depositStatus,
            Instant notifiedAt, Instant participatedAt, String message) {
    }
}
