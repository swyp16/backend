package kr.moadream.home.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.moadream.common.LoginMemberId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "홈")
@RequestMapping("/v1/home")
public interface HomeApi {

    @Operation(summary = "홈 요약",
            description = "진행 중인 펀딩 최대 2개(내가 연 펀딩과 참여한 펀딩)와 내 위시리스트 최대 3개(최근에 담은 것부터)를 "
                    + "준다(B01). 둘 다 빈 배열이면 B01-E 다.\n\n"
                    + "화면이 계산하는 값:\n"
                    + "- endDate 는 KST 날짜이고, 그날이 끝나면 마감이다. D-day 는 endDate − 오늘(KST)이다.\n"
                    + "- 달성률은 확인 완료 금액 기준이고 소수점 아래는 버린다: confirmedAmount × 100 ÷ goalAmount "
                    + "(86,000 / 120,000 → 71%).\n"
                    + "- 내가 연 펀딩(OPENER)의 '목표까지' = goalAmount − confirmedAmount.\n"
                    + "- 참여한 펀딩(PARTICIPANT)의 '남은 금액' = goalAmount − (confirmedAmount + pendingAmount).\n"
                    + "- imageUrl 은 사진이 없으면 null 이다.\n\n"
                    + "펀딩 기능이 아직 없어 실제 서버의 fundings 는 늘 빈 배열이다. mock 서버는 두 개를 준다.")
    @GetMapping("/summary")
    HomeResponse summary(@LoginMemberId String memberId);
}
