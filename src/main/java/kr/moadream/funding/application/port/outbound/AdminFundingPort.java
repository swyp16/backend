package kr.moadream.funding.application.port.outbound;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Item;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Search;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

public interface AdminFundingPort {

    /** search.status 는 now 기준의 지금 상태로 거른다. 개설 시각 최신순, 같으면 id 내림차순이다. */
    PageResponse<Stored> search(Search search, Instant now, PageQuery query);

    Optional<StoredDetail> findById(String fundingId);

    /**
     * @param storedStatus 저장된 상태. 지금 상태는 FundingProgressCalculator 로 계산한다
     */
    record Stored(String id, FundingType type, FundingStatus storedStatus, String recipientName, String ownerId,
            long goalAmount, LocalDate endDate, Instant deadlineAt, Instant openedAt) {
    }

    /** accountNumber, holderName 은 복호화한 원문이다. 가리지 않은 채로 밖에 내보내지 않는다. */
    record StoredDetail(Stored funding, int extensionCount, Instant canceledAt, String participationCode,
            String bankCode, String accountNumber, String holderName, List<Item> items) {

        public StoredDetail {
            items = List.copyOf(items);
        }

        @Override
        public String toString() {
            return "StoredDetail[funding=" + funding + ", extensionCount=" + extensionCount + ", canceledAt="
                    + canceledAt + ", participationCode=" + participationCode + ", bankCode=" + bankCode
                    + ", accountNumber=***, holderName=***, items=" + items + "]";
        }
    }
}
