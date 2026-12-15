package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "축하 메시지", description = "목표를 이룬 펀딩의 축하 메시지를 받는 사람이 본다(F-3, F04). "
        + "경로의 토큰은 선물 공개 링크의 토큰이다. 열 수 있는 사람은 받는 사람(선물 공개 링크 소지자, 연결된 계정, "
        + "내 위시 펀딩의 개설자)뿐이고, 목표를 이루기 전이거나 열 수 없는 사람이거나 없는 토큰이면 모두 같은 "
        + "404(NOT_FOUND)다. 축하 메시지가 들어오기 전까지 실제 서버는 어떤 요청이든 404다. "
        + "mock 서버는 정해진 토큰으로 화면 분기를 보여 준다.")
@RequestMapping("/v1/fundings/gift/{giftToken}/messages")
public interface FundingCongratsApi {

    @Operation(summary = "축하 메시지 요약",
            description = "메시지 수와 아바타용 이름 목록을 준다(F04). 로그인이 필요 없다. 삭제한 메시지는 뺀다. "
                    + "메시지만 남긴 사람도 들어간다. 메시지가 없으면 messageCount 0, authorNames 빈 배열이고 "
                    + "화면은 빈 화면(F04-E)을 보여 준다.\n\n"
                    + "mock 서버: mock-gift-token-001 은 메시지 3개, mock-gift-token-002 는 메시지가 없고, "
                    + "그 밖의 값(mock-gift-token-wait 포함)은 404 다.")
    @GetMapping("/summary")
    CongratsSummaryResponse summary(
            @Parameter(description = "선물 공개 링크의 토큰", example = "mock-gift-token-001")
            @PathVariable String giftToken);

    @Operation(summary = "축하 메시지 목록",
            description = "메시지 카드 목록을 준다(F04-V1, F04-V2_1). 로그인이 필요 없다. 삭제한 메시지는 뺀다. "
                    + "메시지만 남긴 사람의 메시지도 들어간다. 없으면 items 가 빈 배열이다. "
                    + "read 는 로그인한 받는 사람의 읽음 기록이고, 로그인하지 않았으면 모두 false 다. "
                    + "mock 서버는 범위를 넘는 page(예: page=1)면 빈 items 를 준다(totalCount 는 그대로다).\n\n"
                    + "정렬: 작성 일시 내림차순, id 내림차순")
    @GetMapping
    PageResponse<CongratsMessageResponse> list(
            @Parameter(description = "선물 공개 링크의 토큰", example = "mock-gift-token-001")
            @PathVariable String giftToken,
            @LoginMemberId(required = false) String memberId,
            @Valid @ParameterObject PageQuery query);

    @Operation(summary = "축하 메시지 읽음 저장",
            description = "카드를 닫을 때 그 카드를 읽음으로 저장한다. 기기가 바뀌어도 유지되므로 로그인이 필요하다"
                    + "(로그인하지 않으면 401). 이미 읽은 카드에 다시 불러도 204 다. "
                    + "열 수 없는 펀딩이거나 이 펀딩의 메시지가 아니면 404(NOT_FOUND)다.\n\n"
                    + "mock 서버: mock-gift-token-001 의 메시지 Mock0Msg0001~Mock0Msg0003 은 204, 그 밖의 값은 404 다.")
    @PutMapping("/{messageId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(
            @Parameter(description = "선물 공개 링크의 토큰", example = "mock-gift-token-001")
            @PathVariable String giftToken,
            @Parameter(description = "메시지 ID", example = "Mock0Msg0001")
            @PathVariable String messageId,
            @LoginMemberId String memberId);
}
