package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** 펀딩 기능이 들어오기 전까지 계약만 보이고 404를 준다(ADR 0038). */
@RestController
@Profile("!mock")
class MyActivityController implements MyActivityApi {

    @Override
    public PageResponse<OpenedFundingResponse> listOpened(String memberId, PageQuery query) {
        throw new NotFoundException();
    }

    @Override
    public PageResponse<ParticipatedFundingResponse> listParticipated(String memberId, PageQuery query) {
        throw new NotFoundException();
    }

    @Override
    public PageResponse<ReceivedGiftResponse> listReceived(String memberId, PageQuery query) {
        throw new NotFoundException();
    }
}
