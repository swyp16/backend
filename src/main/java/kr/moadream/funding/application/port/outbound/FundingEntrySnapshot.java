package kr.moadream.funding.application.port.outbound;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import kr.moadream.funding.domain.FundingParticipation;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

/**
 * 입장 판단에 필요한 펀딩 값. 14-58 펀딩 저장 구조가 채운다.
 *
 * @param storedStatus   저장된 상태(취소·확정된 최종 상태). 지금 상태는 FundingProgressCalculator 로 계산한다
 * @param endDate        마감일(KST). 다음 날 00:00 KST 부터 마감이다
 * @param participations 확인 대기·확인 완료 등 입금 상태를 포함한 참여 내역 전부
 */
public record FundingEntrySnapshot(
        String id,
        String ownerId,
        FundingType type,
        FundingStatus storedStatus,
        long goalAmount,
        LocalDate endDate,
        List<FundingParticipation> participations) {

    public FundingEntrySnapshot {
        Objects.requireNonNull(id);
        Objects.requireNonNull(ownerId);
        Objects.requireNonNull(type);
        Objects.requireNonNull(storedStatus);
        Objects.requireNonNull(endDate);
        participations = List.copyOf(participations);
    }
}
