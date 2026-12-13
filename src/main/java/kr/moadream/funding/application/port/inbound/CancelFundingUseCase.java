package kr.moadream.funding.application.port.inbound;

import java.time.Instant;

public interface CancelFundingUseCase {

    /**
     * 개설자가 마감 전에 펀딩을 취소한다. 되돌릴 수 없다. 이미 취소한 펀딩이면 처음 취소한 결과를 그대로 돌려준다.
     *
     * @throws kr.moadream.common.NotFoundException 없는 펀딩이거나 개설자가 아니다
     * @throws FundingCancelNotAllowedException     마감됐거나 달성·실패로 끝났다
     */
    Result cancel(String memberId, String fundingId);

    record Result(String fundingId, Instant canceledAt) {
    }
}
