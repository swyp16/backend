package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import kr.moadream.common.LoginMemberId;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "펀딩 참여")
@RequestMapping("/v1/fundings/{fundingId}/participations")
public interface FundingParticipationApi {

    @Operation(summary = "추가 참여 가능 금액 조회(E02)",
            description = "확인 완료와 확인 대기 금액을 뺀 최신 금액이다. 조회는 금액을 예약하지 않는다. "
                    + "열람 권한이 없거나 펀딩이 없으면 공통 404다. 개설자와 참여할 수 없는 상태는 409다.")
    @GetMapping("/amount-limit")
    FundingAmountLimitResponse amountLimit(@LoginMemberId String memberId, @PathVariable String fundingId);

    @Operation(summary = "송금 안내(E03)",
            description = "진행 중이며 열람 권한이 있는 펀딩의 은행·계좌·예금주를 조회한다. "
                    + "금액을 예약하지 않는다. 한도 초과 시 409 PARTICIPATION_AMOUNT_EXCEEDED와 availableAmount를 준다.")
    @GetMapping("/transfer-guide")
    FundingTransferGuideResponse transferGuide(@LoginMemberId String memberId, @PathVariable String fundingId,
            @RequestParam @Positive long amount);

    @Operation(summary = "송금 알림 저장(E05)",
            description = "금액과 선택 메시지를 확인 대기로 저장한다. 열람 권한이 없거나 펀딩이 없으면 공통 404다. "
                    + "한도 초과(E02-2)는 409 PARTICIPATION_AMOUNT_EXCEEDED와 availableAmount를 준다. "
                    + "이미 확인 대기·완료인 건(L03)은 409 PARTICIPATION_ALREADY_NOTIFIED와 기존 participationId, "
                    + "notifiedAt, notifiedAmount, depositStatus를 준다. "
                    + "미입금 재신고는 409 PARTICIPATION_RENOTIFICATION_NOT_ALLOWED다. "
                    + "개설자 참여는 409 OWN_FUNDING_PARTICIPATION_NOT_ALLOWED, "
                    + "참여할 수 없는 펀딩은 409 FUNDING_PARTICIPATION_NOT_ALLOWED다.")
    @ApiResponse(responseCode = "201", description = "송금 알림 저장")
    @ApiResponse(responseCode = "400", description = "BAD_REQUEST")
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED")
    @ApiResponse(responseCode = "404", description = "NOT_FOUND 또는 MEMBER_NOT_FOUND")
    @ApiResponse(responseCode = "409", description = "한도 초과, 중복 알림 또는 참여 불가")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FundingParticipationResponse notifyTransfer(@LoginMemberId String memberId, @PathVariable String fundingId,
            @Valid @RequestBody FundingParticipationRequest request);
}
