package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.Policy;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "펀딩 개설")
@RequestMapping("/v1/fundings")
public interface FundingOpeningApi {

    @Operation(summary = "펀딩 개설 최종 제출(C03-F)",
            description = """
                    로그인 회원이 개설한다. 예금주 확인(VERIFIED)이 반환한 lookupId를 보낸다.
                    MY_WISH는 wishItemIds를 선택 순서대로 보내고 받는 사람은 로그인 회원이다.
                    SURPRISE는 recipientName과 items를 보낸다. 첫 상품이 대표 상품이다.
                    목표 금액 기본값은 상품 가격의 합계이고 goalAmount로 바꿀 수 있다.
                    개설 후 목표 금액을 바꿀 수 없다는 확인을 받은 뒤 goalConfirmed=true를 보낸다.
                    1주·2주·한 달·직접 지정 모두 최종 선택한 KST 날짜를 endDate(yyyy-MM-dd)로 보낸다.
                    오늘부터 6개월까지 가능하며 화면에는 해당 날짜 23:59, 실제 마감은 다음 날 00:00 KST다.
                    성공(C04)은 201이며, 같은 lookupId로 같은 요청을 다시 보내면 기존 201 응답을 돌려준다.

                    L04에서는 입력을 유지한다. 잘못된 값은 400 BAD_REQUEST 또는 FUNDING_OPEN_INVALID,
                    로그인 필요는 401, 조회 기록이나 위시 상품을 찾을 수 없으면 404 NOT_FOUND,
                    사용 불가 또는 이미 다른 요청에 쓰인 조회 기록은 409 FUNDING_LOOKUP_UNAVAILABLE,
                    저장 실패는 500 FUNDING_OPEN_FAILED다. 저장 실패 후에는 같은 요청으로 다시 시도할 수 있다.
                    mock: V1StGXR8Z5jd는 성공, MockOpenFail은 500, 그 밖의 lookupId는 404다.
                    mock 성공은 MY_WISH가 Mock0Fund013·MOA004, SURPRISE가 Mock0Fund014·MOA005이고,
                    입장 mock에 이 링크나 코드를 보내면 개설자(OWNER) 상세(DETAIL)가 열린다.
                    """ + "목표 금액 최소 " + Policy.GOAL_MIN_AMOUNT + "원.")
    @ApiResponse(responseCode = "201", description = "C04 개설 완료",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = OpenFundingResponse.class)))
    @ApiResponse(responseCode = "400", description = "BAD_REQUEST 또는 FUNDING_OPEN_INVALID",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND 또는 MEMBER_NOT_FOUND",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "FUNDING_LOOKUP_UNAVAILABLE",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "500", description = "FUNDING_OPEN_FAILED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OpenFundingResponse open(@LoginMemberId String memberId, @Valid @RequestBody OpenFundingRequest request);
}
