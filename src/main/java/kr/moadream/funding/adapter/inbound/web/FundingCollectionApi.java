package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "모금 현황", description = "개설자 본인만 본다. 없는 펀딩이거나 개설자가 아니면 404(NOT_FOUND)다. "
        + "참여 기능이 들어오기 전까지 실제 서버는 로그인하면 항상 404를 준다(로그인하지 않으면 401). "
        + "mock 서버는 예시 데이터를 준다. mock 이 아는 펀딩은 Mock0Fund001(진행 중, 확인 대기 2건), "
        + "Mock0Fund013(참여 없음, 마감 임박 배너), Mock0Fund014(참여 없음, 연장 횟수 없음), Mock0Fund003(달성), "
        + "Mock0Fund004(실패, 확인 대기 1건 남음), Mock0Fund005(취소)이고 그 밖의 ID는 404다.")
@RequestMapping("/v1/fundings/{fundingId}/collection")
public interface FundingCollectionApi {

    @Operation(summary = "모금 현황 요약(D01)",
            description = "펀딩 이름, 상태, 마감일과 남은 날 수, 모인 금액과 목표, 달성률, 목표까지 남은 금액을 준다. "
                    + "확인 대기 배너(D01-3)의 건수·합계와 탭별 건수(pendingCount, confirmedCount, totalCount), "
                    + "기간을 연장할 수 있는지(extendable), 마감 임박 배너(D01-10)를 보여 줄지(deadlineBannerVisible), "
                    + "다시 보여 줄 공유 링크와 참여코드도 함께 준다. 끝난 펀딩도 조회할 수 있다.")
    @ApiResponse(responseCode = "200", description = "모금 현황 요약",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = FundingCollectionResponse.class)))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND. 없는 펀딩이거나 개설자가 아니다",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    FundingCollectionResponse get(@LoginMemberId String memberId, @PathVariable String fundingId);

    @Operation(summary = "모금 현황 참여자 목록(D01)",
            description = "송금 알림을 통장과 대조할 목록이다. 롤링페이퍼 메시지 내용은 주지 않는다. "
                    + "tab=PENDING(기본)은 확인 대기 건만, tab=CONFIRMED 는 확인 완료 건만, tab=ALL 은 전체다. "
                    + "끝난 펀딩의 돌려줄 사람 목록(D01-F)은 tab=CONFIRMED 다. 없으면 items 가 빈 배열이다. "
                    + "mock 서버는 범위를 넘는 page 면 빈 items 를 준다(totalCount 는 그대로다).\n\n"
                    + "정렬: PENDING 과 CONFIRMED 는 송금 알림 시각 내림차순, id 내림차순. "
                    + "ALL 은 확인 대기, 그다음 확인 완료·미입금, 메시지만 남긴 건 순서이고 "
                    + "각 묶음 안에서 송금 알림 시각 내림차순, id 내림차순")
    @ApiResponse(responseCode = "200", description = "참여자 목록. 없으면 items 가 빈 배열이다")
    @ApiResponse(responseCode = "400", description = "BAD_REQUEST. tab, page, size 값이 잘못됐다",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "UNAUTHORIZED",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "NOT_FOUND. 없는 펀딩이거나 개설자가 아니다",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/participations")
    PageResponse<CollectionParticipationResponse> listParticipations(@LoginMemberId String memberId,
            @PathVariable String fundingId,
            @Parameter(description = "목록 탭. PENDING(확인 대기), CONFIRMED(확인 완료), ALL(전체). 비우면 PENDING")
            @RequestParam(defaultValue = "PENDING") CollectionTab tab,
            @Valid @ParameterObject PageQuery query);
}
