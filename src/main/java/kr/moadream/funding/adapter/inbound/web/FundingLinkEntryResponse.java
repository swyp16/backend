package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.moadream.funding.application.port.inbound.LinkEntryView;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.LinkEntryResult;

public record FundingLinkEntryResponse(
        @Schema(description = "펀딩 ID(공유 링크의 값). CODE_REQUIRED 면 null", example = "Mock0Fund002")
        String fundingId,
        @Schema(description = "DETAIL 상세(E01), PARTICIPATION_CLOSED 참여 마감(E01-A2), "
                + "ENDED_DETAIL 종료 상세(계좌 정보 없음), CODE_REQUIRED 참여코드 입력(A04)")
        LinkEntryResult result,
        @Schema(description = "OWNER 개설자(D01로 갈 수 있다), GUEST 그 밖의 회원. CODE_REQUIRED 면 null")
        FundingRole role,
        @Schema(description = "지금 상태. CODE_REQUIRED 면 null")
        FundingStatus status) {

    static FundingLinkEntryResponse from(LinkEntryView view) {
        return new FundingLinkEntryResponse(view.fundingId(), view.result(), view.role(), view.status());
    }
}
