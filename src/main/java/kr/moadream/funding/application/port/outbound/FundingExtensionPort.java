package kr.moadream.funding.application.port.outbound;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import kr.moadream.funding.domain.FundingStatus;

public interface FundingExtensionPort {

    /** 펀딩 행을 트랜잭션 끝까지 잠근다. 같은 펀딩의 연장 요청이 한 줄로 선다. */
    Optional<Target> lock(String fundingId);

    /** {@link #lock}으로 잠근 펀딩의 마감을 바꾸고 연장 횟수를 하나 올린다. */
    void extend(String fundingId, LocalDate endDate, Instant deadlineAt);

    /**
     * @param storedStatus 저장된 상태. 지금 상태는 FundingProgressCalculator 로 계산한다
     * @param openedDate   개설한 날(KST). 최대 기간은 이날부터 센다
     */
    record Target(String ownerId, FundingStatus storedStatus, long goalAmount, LocalDate endDate,
            Instant deadlineAt, int extensionCount, LocalDate openedDate) {
    }
}
