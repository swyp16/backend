package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.common.NotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 선물 공개 조회가 들어오기 전까지 계약만 보이고 404를 준다(ADR 0038). */
@RestController
@Profile("!mock")
class FundingGiftController implements FundingGiftApi {

    @Override
    public FundingGiftResponse reveal(String giftToken) {
        throw new NotFoundException();
    }
}
