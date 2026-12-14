package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "모금 현황")
@RequestMapping("/v1/fundings/{fundingId}/participations/{participationId}")
public interface DepositStatusApi {

    @Operation(summary = "입금 상태 변경(D01-1 · D01-2 · D01-7)",
            description = """
                    개설자가 송금 알림 한 건을 확인 완료(CONFIRMED)나 미입금(UNPAID)으로 바꾼다.
                    허용하는 변경은 확인 대기 → 확인 완료, 확인 대기 → 미입금, 미입금 → 확인 완료 세 가지다.
                    이미 그 상태인 건에 같은 값을 다시 보내면 아무것도 바꾸지 않고 지금 값을 200으로 돌려준다
                    (연타해도 한 번만 반영). 끝난 펀딩(달성·실패·취소)에 남은 확인 대기 건도 바꿀 수 있다.
                    응답의 금액·건수(pendingCount, confirmedCount)·펀딩 상태로 모금 현황 요약과 탭 건수를 고치고, participantName 으로 토스트를 띄운다.
                    참여 기능이 들어오기 전까지 실제 서버는 로그인하면 항상 404를 준다.

                    로그인 필요는 401, 탈퇴한 회원은 404 MEMBER_NOT_FOUND, 잘못된 depositStatus 는 400 BAD_REQUEST,
                    없는 펀딩·개설자가 아님·그 펀딩의 참여 내역이 아님은 404 NOT_FOUND,
                    허용하지 않는 변경(확인 완료 → 미입금, 메시지만 남긴 건)은 409 DEPOSIT_STATUS_CHANGE_NOT_ALLOWED다.
                    미확정(기획 회의 안건): 미입금 → 확인 완료로 목표를 넘을 때의 처리,
                    실패·취소 뒤 남은 건을 확인해 목표에 닿을 때의 펀딩 상태(지금 안은 끝난 상태 유지).
                    mock: 모금 현황 mock 의 참여 내역으로 계산하고 상태를 저장하지 않는다.
                    Mock0Fund001 의 Mock0Part001·Mock0Part002(확인 대기), Mock0Part005(미입금)는 바꿀 수 있고,
                    Mock0Part003(확인 완료)을 UNPAID 로 바꾸거나 Mock0Part004(메시지만)를 바꾸면 409다.
                    Mock0Fund004 의 Mock0Part009 는 실패한 펀딩에 남은 확인 대기 건이다(펀딩 상태는 FAILED 그대로).
                    """)
    @ApiResponse(responseCode = "200", description = "변경 완료 또는 이미 그 상태",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ChangeDepositStatusResponse.class)))
    @ApiResponse(responseCode = "400", description = "BAD_REQUEST",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND 또는 MEMBER_NOT_FOUND(탈퇴한 회원)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "DEPOSIT_STATUS_CHANGE_NOT_ALLOWED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/deposit-status")
    ChangeDepositStatusResponse change(@LoginMemberId String memberId, @PathVariable String fundingId,
            @PathVariable String participationId, @Valid @RequestBody ChangeDepositStatusRequest request);
}
