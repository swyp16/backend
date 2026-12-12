package kr.moadream.funding.application.port.inbound;

import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.LinkEntryResult;

/**
 * CODE_REQUIRED 면 fundingId, role, status 가 모두 null 이다. 없는 펀딩과 권한 없는 친구 몰래 펀딩의 응답이
 * 요청한 ID와 상관없이 똑같아야 펀딩이 있는지 드러나지 않는다.
 */
public record LinkEntryView(String fundingId, LinkEntryResult result, FundingRole role, FundingStatus status) {

    public static final LinkEntryView CODE_REQUIRED =
            new LinkEntryView(null, LinkEntryResult.CODE_REQUIRED, null, null);
}
