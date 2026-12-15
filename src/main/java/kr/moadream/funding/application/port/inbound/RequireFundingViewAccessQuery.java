package kr.moadream.funding.application.port.inbound;

import kr.moadream.funding.domain.FundingRole;

public interface RequireFundingViewAccessQuery {

    /** 상세 조회의 상태 검사보다 먼저 호출한다. 없는 펀딩과 열람 권한이 없는 펀딩은 공통 404다. */
    FundingRole requireViewAccess(String memberId, String fundingId);
}
