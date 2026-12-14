package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "펀딩 개설")
@RequestMapping("/v1/fundings")
public interface AccountHolderApi {

    @Operation(summary = "받을 계좌 예금주 조회",
            description = "은행과 계좌번호로 예금주를 조회한다(C03). 항상 200이고 result 로 나눈다. "
                    + "bankCode 는 은행 목록(GET /v1/fundings/banks)의 code 다. 목록에 없으면 400 BANK_NOT_SUPPORTED 다. "
                    + "VERIFIED 면 예금주 이름과 lookupId 를 준다(C03-V). 펀딩을 열 때 lookupId 를 보내고, 예금주는 고칠 수 없다. "
                    + "NOT_FOUND 는 계좌가 없거나 입금을 받을 수 없는 계좌다(C03-E). "
                    + "UNAVAILABLE 은 은행 점검이나 연결 오류다(C03-V2). 잠시 후 다시 조회한다. "
                    + "조회가 끝나기 전에 또 요청하면 409 ACCOUNT_LOOKUP_IN_PROGRESS 다. "
                    + "회원마다 하루(KST) 5회까지 조회할 수 있고, 넘으면 429 ACCOUNT_LOOKUP_LIMIT_EXCEEDED 다. "
                    + "VERIFIED 와 NOT_FOUND 만 횟수에 들어가고 UNAVAILABLE 은 들어가지 않는다. "
                    + "mock 서버와 로컬은 실제로 조회하지 않는다. 계좌 끝자리 0000 은 NOT_FOUND, 9999 는 UNAVAILABLE, "
                    + "그 밖에는 예금주 홍길동으로 VERIFIED 다.")
    @ApiResponse(responseCode = "200", description = "조회 결과. result 가 VERIFIED, NOT_FOUND, UNAVAILABLE 중 하나다",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = AccountHolderResponse.class)))
    @ApiResponse(responseCode = "400", description = "BAD_REQUEST(bankCode, accountNumber 형식이 잘못됐다) 또는 BANK_NOT_SUPPORTED(은행 목록에 없는 코드)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "ACCOUNT_LOOKUP_IN_PROGRESS. 먼저 보낸 조회가 아직 끝나지 않았다",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "ACCOUNT_LOOKUP_LIMIT_EXCEEDED. 오늘 조회할 수 있는 횟수를 다 썼다",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/account-holder")
    AccountHolderResponse lookup(
            @LoginMemberId String memberId,
            @Valid @RequestBody AccountHolderRequest request);
}
