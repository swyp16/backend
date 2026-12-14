package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.Policy;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "펀딩 입장", description = "공유 링크(/f/{fundingId})와 참여코드로 펀딩에 들어온다. "
        + "실제 입장 연동 전까지 실제 서버는 로그인하면 404(NOT_FOUND)를 준다"
        + "(로그인하지 않으면 401, 요청 형식이 틀리면 400). mock 서버는 정해진 입력값으로 화면 분기를 보여 준다.")
@RequestMapping("/v1/fundings")
public interface FundingEntryApi {

    @Operation(summary = "공유 링크 입장",
            description = "공유 링크 /f/{fundingId} 로 들어온 회원이 열 화면을 준다. 로그인이 필요하다. "
                    + "로그인하지 않았으면 401이고, 프론트는 이름 없는 초대 화면(A03)을 보여 준 뒤 "
                    + "로그인 시작에 returnTo=/f/{fundingId} 를 넣는다. 로그인하면 같은 링크로 돌아온다.\n\n"
                    + "result: DETAIL 펀딩 상세(E01), PARTICIPATION_CLOSED 확인 대기 합계로 참여 마감(E01-A2), "
                    + "ENDED_DETAIL 목표 달성·실패·취소된 종료 상세(계좌 정보는 보이지 않는다), "
                    + "CODE_REQUIRED 참여코드 입력(A04). 친구 몰래 펀딩인데 개설자도 아니고 코드를 맞힌 적도 없으면 "
                    + "CODE_REQUIRED 다. 없는 fundingId 도 똑같이 CODE_REQUIRED 다. "
                    + "이때 fundingId, role, status 는 모두 null 이라 응답이 요청한 ID와 상관없이 같다. "
                    + "A04에서 코드를 보낼 때 fundingId 는 링크 주소의 값을 쓴다.\n\n"
                    + "role: OWNER 면 모금 현황(D01)으로 갈 수 있다. GUEST 는 그 밖의 회원이다.\n\n"
                    + "mock 서버: Mock0Fund001 은 내가 연 진행 중 펀딩(OWNER, DETAIL), Mock0Fund002 는 진행 중(DETAIL), "
                    + "Mock0Fund012 는 참여 마감(PARTICIPATION_CLOSED), Mock0Fund006 은 목표 달성(ENDED_DETAIL), "
                    + "Mock0Fund003(달성)·Mock0Fund004(실패)·Mock0Fund005(취소)는 내가 연 끝난 펀딩(OWNER, ENDED_DETAIL), "
                    + "Mock0Fund013(내 위시)·Mock0Fund014(친구 몰래)는 개설 mock 으로 막 연 펀딩(OWNER, DETAIL), "
                    + "그 밖의 값은 CODE_REQUIRED 다.")
    @GetMapping("/{fundingId}/entry")
    FundingLinkEntryResponse enterLink(@LoginMemberId String memberId, @PathVariable String fundingId);

    @Operation(summary = "참여코드 입력",
            description = "참여코드(A04)를 확인한다. 로그인이 필요하다. 영문·숫자 "
                    + Policy.PARTICIPATION_CODE_LENGTH + "자리이고 대소문자를 가리지 않는다(서버가 대문자로 바꾼다). "
                    + "공유 링크에서 A04로 왔으면 fundingId 에 그 링크의 펀딩 ID를 넣는다. "
                    + "그러면 코드가 그 펀딩의 것일 때만 맞힌 것으로 본다.\n\n"
                    + "맞히면 친구 몰래 펀딩의 접근 권한이 남아, 다음에 같은 링크로 오면 코드를 다시 묻지 않는다. "
                    + "result: DETAIL 펀딩 상세(E01), PARTICIPATION_CLOSED 확인 대기 합계로 참여 마감(E01-A2), "
                    + "CLOSED 목표 달성·실패·취소로 마감 안내(S-2). role 이 OWNER 면 모금 현황(D01)으로 갈 수 있다.\n\n"
                    + "틀리면 400 PARTICIPATION_CODE_INVALID(A04-E)다. 형식이 틀린 값, 없는 코드, 링크의 펀딩과 다른 코드를 "
                    + "구분하지 않는다. 회원마다 " + Policy.PARTICIPATION_CODE_MAX_FAILURES
                    + "번 틀리면 잠기고 그 응답부터 429 PARTICIPATION_CODE_LOCKED(A04-L)다. "
                    + "본문의 remainingSeconds(초)와 Retry-After 헤더가 남은 잠금 시간이다. 잠긴 동안은 맞는 코드도 429다. "
                    + "잠금이 끝나면 횟수가 처음으로 돌아가, 다음 오입력은 새 시도의 1번째(400)다. "
                    + "맞혀도 횟수가 처음으로 돌아간다. code 가 없으면 400 BAD_REQUEST 다.\n\n"
                    + "mock 서버: MOA001 은 DETAIL(Mock0Fund002), MOA002 는 PARTICIPATION_CLOSED(Mock0Fund012), "
                    + "MOA003 은 CLOSED(Mock0Fund006, ACHIEVED), MOA004(Mock0Fund013)·MOA005(Mock0Fund014)는 개설 mock 으로 "
                    + "막 연 펀딩(OWNER, DETAIL), MOA006 은 모금 현황 mock 의 내 펀딩(Mock0Fund001, OWNER, DETAIL), "
                    + "MOA007(Mock0Fund003, 달성)·MOA008(Mock0Fund004, 실패)·MOA009(Mock0Fund005, 취소)는 "
                    + "내가 연 끝난 펀딩(OWNER, CLOSED), LOCKED 는 429(막 잠긴 상태의 남은 시간), 그 밖의 값과 "
                    + "fundingId 가 다른 경우는 400 PARTICIPATION_CODE_INVALID 다.")
    @PostMapping("/participation-code")
    ParticipationCodeResponse submitCode(@LoginMemberId String memberId,
            @Valid @RequestBody ParticipationCodeRequest request);
}
