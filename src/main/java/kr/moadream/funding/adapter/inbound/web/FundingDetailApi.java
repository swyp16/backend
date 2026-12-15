package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.moadream.common.LoginMemberId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "펀딩 상세")
@RequestMapping("/v1/fundings")
public interface FundingDetailApi {

    @Operation(summary = "참여자 펀딩 상세(E01)",
            description = "로그인 후 열람 권한이 있는 펀딩의 진행 상태, 개설 시점 상품, 모금 집계와 내 참여를 조회한다. "
                    + "role이 OWNER이면 D01로 이동한다. L01은 내 입금 상태가 PENDING 또는 CONFIRMED, L02는 UNPAID다. "
                    + "MESSAGE_ONLY는 금액 참여로 간주하지 않는다. canParticipate는 신규 금액 참여 가능 여부다. "
                    + "participantNames는 확인 대기·완료 참여자의 표시 이름 일부다. 다른 회원의 입금 상태·금액과 "
                    + "메시지는 응답에 포함하지 않는다. 계좌는 송금 안내 API에서만 내려준다.")
    @ApiResponse(responseCode = "200", description = "참여자 상세")
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND. 없는 펀딩 또는 열람 권한 없음")
    @GetMapping("/{fundingId}")
    FundingDetailResponse get(@LoginMemberId String memberId, @PathVariable String fundingId);
}
