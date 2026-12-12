package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import kr.moadream.funding.application.port.inbound.CodeEntryView;
import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;

public record ParticipationCodeResponse(
        @Schema(description = "코드가 가리키는 펀딩 ID", example = "Mock0Fund002")
        String fundingId,
        @Schema(description = "DETAIL 상세(E01), PARTICIPATION_CLOSED 참여 마감(E01-A2), CLOSED 마감 안내(S-2)")
        CodeEntryResult result,
        @Schema(description = "OWNER 개설자(D01로 갈 수 있다), GUEST 그 밖의 회원")
        FundingRole role,
        @Schema(description = "지금 상태")
        FundingStatus status) {

    static ParticipationCodeResponse from(CodeEntryView view) {
        return new ParticipationCodeResponse(view.fundingId(), view.result(), view.role(), view.status());
    }
}
