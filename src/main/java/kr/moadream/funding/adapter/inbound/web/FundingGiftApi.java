package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "선물 공개", description = "선물 공개 링크의 토큰으로 받는 사람이 선물 정보를 본다(F03 → F03-1 → F05). "
        + "로그인하지 않아도 부를 수 있다. 선물 공개 조회가 들어오기 전까지 실제 서버는 로그인 여부와 상관없이 "
        + "404(NOT_FOUND)를 준다. mock 서버는 정해진 토큰으로 화면 분기를 보여 준다.")
@RequestMapping("/v1/fundings/gift")
public interface FundingGiftApi {

    @Operation(summary = "선물 공개 조회",
            description = "선물 공개 링크의 토큰으로 선물 정보를 준다(F03). 로그인이 필요 없다. "
                    + "토큰은 펀딩 ID, 참여코드와 다른 추측하기 어려운 값이고 만료가 없다.\n\n"
                    + "result: REVEALED 선물 공개(F03 → F03-1 → F05). 받는 사람 이름, 친구 수(송금이 확인 완료된 사람만), "
                    + "대표 상품(사진·쇼핑몰명·상품명), 나머지 상품 이름, 개설자 이름을 준다. "
                    + "NOT_READY 목표를 이루기 전이라 '준비 중' 안내를 보여 준다. 이때 다른 값은 null, 0, 빈 배열이다. "
                    + "내 위시 펀딩도 같은 흐름이고, 받는 사람과 개설자가 같은 이름이다. "
                    + "내 활동 받은 선물(B03-G) 카드로 들어와도 같은 응답이다.\n\n"
                    + "없는 토큰은 404 NOT_FOUND 다. 연출은 매번 보여 주므로 서버에 본 기록을 남기지 않는다. "
                    + "선물 공개 조회가 들어오기 전까지 실제 서버는 어떤 토큰이든 404다. "
                    + "친구 수는 참여 기능이 들어오기 전까지 0이다.\n\n"
                    + "mock 서버: mock-gift-token-001 은 상품 2개인 친구 몰래 펀딩(REVEALED), "
                    + "mock-gift-token-002 는 상품 1개인 내 위시 펀딩(REVEALED, 받는 사람이 개설자), "
                    + "mock-gift-token-wait 는 준비 중(NOT_READY), 그 밖의 값은 404 다.")
    @GetMapping("/{giftToken}")
    FundingGiftResponse reveal(
            @Parameter(description = "선물 공개 링크의 토큰", example = "mock-gift-token-001")
            @PathVariable String giftToken);
}
