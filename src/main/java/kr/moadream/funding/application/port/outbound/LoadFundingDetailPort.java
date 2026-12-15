package kr.moadream.funding.application.port.outbound;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

public interface LoadFundingDetailPort {

    Optional<Funding> findFunding(String fundingId);

    List<Item> findItems(String fundingId);

    record Funding(String ownerId, FundingType type, String recipientName, long goalAmount, LocalDate endDate,
            Instant deadlineAt, FundingStatus storedStatus, Instant canceledAt) {
    }

    record Item(String name, long price, String storeName, String url, String imageKey) {
    }
}
