package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "펀딩 개설")
@RequestMapping("/v1/fundings")
public interface BankApi {

    @Operation(summary = "받을 계좌 은행 목록",
            description = "받을 계좌로 고를 수 있는 금융기관이다(C03). 은행, 상호금융, 증권사가 들어 있고 보여 줄 순서로 준다. "
                    + "code 를 예금주 조회의 bankCode 로 보낸다. 목록에 없는 코드로 조회하면 400 BANK_NOT_SUPPORTED 다. "
                    + "저축은행은 기관과 관계없이 050 하나다. "
                    + "예: KB국민은행 004, 신한은행 088, 우리은행 020, 하나은행 081, NH농협은행 011, IBK기업은행 003, "
                    + "카카오뱅크 090, 케이뱅크 089, 토스뱅크 092. "
                    + "mock 서버는 이 가운데 10개만 준다.")
    @ApiResponse(responseCode = "200", description = "금융기관 목록. 보여 줄 순서다",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = BankResponse.class))))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/banks")
    List<BankResponse> list();
}
