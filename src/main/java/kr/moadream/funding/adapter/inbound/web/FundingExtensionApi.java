package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.Policy;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "펀딩 기간 연장")
@RequestMapping("/v1/fundings")
public interface FundingExtensionApi {

    @Operation(summary = "펀딩 기간 연장(D01-4 · D01-4B · D01-4E)",
            description = """
                    개설자가 진행 중(IN_PROGRESS)인 펀딩의 마감일을 늘린다. 참여 마감·달성·실패·취소 상태와
                    마감일이 지난 펀딩은 안 된다. 연장한 마감일도 개설한 날(KST)부터 최대 기간(Policy.FUNDING_MAX_PERIOD) 안이어야 한다.
                    화면에 보이는 지금 마감일을 endDate로 보낸다. 저장된 마감일과 같을 때만 늘리므로
                    연타하거나 응답을 잃고 다시 보내도 한 번만 늘어나고, 뒤에 온 요청은 같은 200 응답을 받는다.
                    같은 200을 받는 것은 직전 연장에 대한 재요청까지다. 그 뒤에 한 번 더 연장했으면 옛 마감일로 보낸
                    요청은 409 FUNDING_EXTEND_NOT_ALLOWED다.
                    연장 안내 메일은 아직 보내지 않는다(발송 수단 미정).

                    로그인 필요는 401, 탈퇴한 회원은 404 MEMBER_NOT_FOUND, 없는 펀딩이거나 개설자가 아니면 404 NOT_FOUND,
                    진행 중이 아니거나 endDate가 지금 마감일과 다르면 409 FUNDING_EXTEND_NOT_ALLOWED,
                    횟수를 다 썼으면 409 FUNDING_EXTEND_LIMIT_EXCEEDED, 최대 기간을 넘으면 409 FUNDING_EXTEND_PERIOD_EXCEEDED다.
                    mock: Mock0Fund001은 성공(남은 횟수 2), Mock0Fund013은 마지막 연장 성공(남은 횟수 0),
                    Mock0Fund014는 FUNDING_EXTEND_LIMIT_EXCEEDED, Mock0Fund003·004·005는 FUNDING_EXTEND_NOT_ALLOWED,
                    그 밖의 ID는 404다. mock은 보낸 endDate에 더한 날짜를 돌려주고 상태를 저장하지 않는다.
                    """ + "한 번에 " + Policy.FUNDING_EXTENSION_DAYS + "일, 최대 " + Policy.FUNDING_EXTENSION_MAX_COUNT + "회.")
    @ApiResponse(responseCode = "200", description = "연장 완료 또는 이미 처리된 같은 요청",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = ExtendFundingResponse.class)))
    @ApiResponse(responseCode = "400", description = "BAD_REQUEST. endDate가 없거나 형식이 틀렸다",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND(없는 펀딩이거나 개설자가 아니다) 또는 MEMBER_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "FUNDING_EXTEND_NOT_ALLOWED, FUNDING_EXTEND_LIMIT_EXCEEDED 또는 FUNDING_EXTEND_PERIOD_EXCEEDED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{fundingId}/extension")
    ExtendFundingResponse extend(@LoginMemberId String memberId, @PathVariable String fundingId,
            @Valid @RequestBody ExtendFundingRequest request);
}
