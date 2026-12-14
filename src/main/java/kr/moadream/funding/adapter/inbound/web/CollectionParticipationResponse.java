package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import kr.moadream.funding.domain.FundingParticipation.DepositStatus;

/** 모금 현황 목록의 한 줄(D01). 롤링페이퍼 메시지 내용은 내려주지 않는다. */
public record CollectionParticipationResponse(
        @Schema(description = "참여 내역 ID. 입금 상태를 바꿀 때 쓴다") String participationId,
        @Schema(description = "참여자의 프로필 이름") String participantName,
        @Schema(description = "송금 알림을 보낸 시각(UTC). 메시지만 남긴 건은 메시지를 남긴 시각이다") Instant notifiedAt,
        @Schema(description = "알린 금액(원). 메시지만 남긴 건은 0") long notifiedAmount,
        @Schema(description = "입금 상태. PENDING(확인 대기), CONFIRMED(확인 완료), UNPAID(미입금), "
                + "MESSAGE_ONLY(메시지만 남김)") DepositStatus depositStatus) {
}
