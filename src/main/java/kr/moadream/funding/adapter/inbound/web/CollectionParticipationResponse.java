package kr.moadream.funding.adapter.inbound.web;

import java.time.Instant;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;

/**
 * 모금 현황 목록의 한 줄(D01). 롤링페이퍼 메시지 내용은 내려주지 않는다.
 *
 * @param participationId 참여 내역 ID. 입금 상태를 바꿀 때 쓴다
 * @param participantName 참여자의 프로필 이름
 * @param notifiedAt      송금 알림을 보낸 시각. 메시지만 남긴 건은 메시지를 남긴 시각이다
 * @param amount          알린 금액(원). 메시지만 남긴 건은 0
 */
public record CollectionParticipationResponse(
        String participationId,
        String participantName,
        Instant notifiedAt,
        long amount,
        DepositStatus depositStatus) {
}
