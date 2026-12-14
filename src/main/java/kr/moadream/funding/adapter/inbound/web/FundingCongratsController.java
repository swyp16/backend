package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 축하 메시지가 들어오기 전까지 계약만 보이고 404를 준다(ADR 0038). */
@RestController
@Profile("!mock")
class FundingCongratsController implements FundingCongratsApi {

    @Override
    public CongratsSummaryResponse summary(String giftToken) {
        throw new NotFoundException();
    }

    @Override
    public PageResponse<CongratsMessageResponse> list(String giftToken, String memberId, PageQuery query) {
        throw new NotFoundException();
    }

    @Override
    public void markRead(String giftToken, String messageId, String memberId) {
        throw new NotFoundException();
    }
}
