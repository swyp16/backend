package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "내 활동", description = "펀딩 기능이 들어오기 전까지 실제 서버는 로그인하면 404(NOT_FOUND)를 준다"
        + "(로그인하지 않으면 401). mock 서버는 예시 데이터를 준다. "
        + "마감일이 지난 펀딩의 status 는 IN_PROGRESS 가 아니다.")
@RequestMapping("/v1/fundings/me")
public interface MyActivityApi {

    @Operation(summary = "내가 연 펀딩",
            description = "내가 연 펀딩을 준다(B03). 없으면 items 가 빈 배열이다(B03-E). "
                    + "카드를 누르면 모금 현황(D01)이다. 펀딩 기능이 들어오기 전까지 실제 서버는 404다. "
                    + "mock 서버는 범위를 넘는 page(예: page=1)면 빈 items 를 준다(totalCount 는 그대로다).\n\n"
                    + "정렬: 펀딩을 연 시각 내림차순, id 내림차순")
    @GetMapping("/opened")
    PageResponse<OpenedFundingResponse> listOpened(@LoginMemberId String memberId,
            @Valid @ParameterObject PageQuery query);

    @Operation(summary = "참여한 펀딩",
            description = "내가 참여한 펀딩을 준다(B03-P). 메시지만 남긴 펀딩도 들어간다. "
                    + "없으면 items 가 빈 배열이다. 카드를 누르면 펀딩 상세(E01)다. 펀딩 기능이 들어오기 전까지 실제 서버는 404다. "
                    + "mock 서버는 범위를 넘는 page(예: page=1)면 빈 items 를 준다(totalCount 는 그대로다).\n\n"
                    + "정렬: 내가 참여한 시각 내림차순, id 내림차순")
    @GetMapping("/participated")
    PageResponse<ParticipatedFundingResponse> listParticipated(@LoginMemberId String memberId,
            @Valid @ParameterObject PageQuery query);

    @Operation(summary = "받은 선물",
            description = "선물 링크로 로그인해 연결한 친구 몰래 펀딩과 완료된 내 위시 펀딩을 준다(B03-G). "
                    + "없으면 items 가 빈 배열이다(B03-G-E). 카드를 누르면 선물 공개(F03)다. 펀딩 기능이 들어오기 전까지 실제 서버는 404다. "
                    + "mock 서버는 범위를 넘는 page(예: page=1)면 빈 items 를 준다(totalCount 는 그대로다).\n\n"
                    + "정렬: 도착 시각 내림차순, id 내림차순")
    @GetMapping("/received")
    PageResponse<ReceivedGiftResponse> listReceived(@LoginMemberId String memberId,
            @Valid @ParameterObject PageQuery query);
}
