package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.moadream.common.LoginMemberId;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "펀딩 취소")
@RequestMapping("/v1/fundings")
public interface FundingCancellationApi {

    @Operation(summary = "펀딩 취소(D01-5 · D01-6)",
            description = """
                    개설자가 마감 전에 펀딩을 취소한다. 되돌릴 수 없다. 참여 마감(PARTICIPATION_CLOSED) 상태에서도 된다.
                    취소한 펀딩은 상태가 CANCELED가 되어 새 참여와 계좌 노출이 막히고, 참여자는 E01-C를 본다.
                    이미 모인 금액의 반환은 서비스가 처리하지 않는다. 화면에서 안내만 한다.
                    이미 취소한 펀딩에 다시 보내면 처음 취소한 결과를 그대로 200으로 돌려준다(연타해도 한 번만 처리).

                    로그인 필요는 401, 탈퇴한 회원은 404 MEMBER_NOT_FOUND, 없는 펀딩이거나 개설자가 아니면 404 NOT_FOUND,
                    마감일이 지났거나 달성·실패로 끝난 펀딩은 409 FUNDING_CANCEL_NOT_ALLOWED다.
                    mock: Mock0Fund001·Mock0Fund013·Mock0Fund014는 취소 성공, Mock0Fund005는 이미 취소한 펀딩(200),
                    Mock0Fund003(달성)·Mock0Fund004(실패)는 409, 그 밖의 ID는 404다. mock은 상태를 저장하지 않는다.
                    """)
    @ApiResponse(responseCode = "200", description = "취소 완료 또는 이미 취소한 펀딩",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = CancelFundingResponse.class)))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND(없는 펀딩이거나 개설자가 아니다) 또는 MEMBER_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "FUNDING_CANCEL_NOT_ALLOWED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{fundingId}/cancel")
    CancelFundingResponse cancel(@LoginMemberId String memberId, @PathVariable String fundingId);
}
