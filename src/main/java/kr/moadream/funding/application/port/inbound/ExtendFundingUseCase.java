package kr.moadream.funding.application.port.inbound;

import java.time.LocalDate;

public interface ExtendFundingUseCase {

    /**
     * 개설자가 진행 중인 펀딩의 마감일을 한 번 늘린다.
     *
     * @param currentEndDate 화면이 알고 있는 지금 마감일. 저장된 마감일과 같을 때만 늘린다.
     *                       이 날짜에서 이미 한 번 늘어난 상태면(연타, 응답을 잃은 재시도) 그 결과를 그대로 돌려준다
     * @throws kr.moadream.common.NotFoundException 없는 펀딩이거나 개설자가 아니다
     * @throws FundingExtensionException            진행 중이 아니거나, 마감일이 다르거나, 횟수를 다 썼다
     */
    Result extend(String memberId, String fundingId, LocalDate currentEndDate);

    /**
     * @param previousEndDate 늘리기 전 마감일
     * @param endDate         새 마감일
     */
    record Result(String fundingId, LocalDate previousEndDate, LocalDate endDate, int remainingExtensionCount) {
    }
}
