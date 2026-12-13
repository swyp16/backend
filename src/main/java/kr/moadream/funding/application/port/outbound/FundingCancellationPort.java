package kr.moadream.funding.application.port.outbound;

import java.time.Instant;
import java.util.Optional;
import kr.moadream.funding.domain.FundingStatus;

public interface FundingCancellationPort {

    /** 펀딩 행을 트랜잭션 끝까지 잠근다. 같은 펀딩의 취소 요청이 한 줄로 선다. */
    Optional<Target> lock(String fundingId);

    /** {@link #lock}으로 잠근 펀딩을 취소 상태로 바꾼다. */
    void cancel(String fundingId, Instant canceledAt);

    /**
     * @param storedStatus 저장된 상태. 지금 상태는 FundingProgressCalculator 로 계산한다
     * @param canceledAt   취소한 시각. 취소하지 않았으면 null
     */
    record Target(String ownerId, FundingStatus storedStatus, long goalAmount, Instant deadlineAt,
            Instant canceledAt) {
    }
}
