package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * 참여 테이블(14-65)이 들어오기 전까지 계약만 보이고 404를 준다(ADR 0038).
 * 구현할 때 extendable 은 기간 연장 서비스와 같은 조건(진행 중, 횟수, 개설일부터 Policy.FUNDING_MAX_PERIOD)으로 계산한다.
 */
@RestController
@Profile("!mock")
class FundingCollectionController implements FundingCollectionApi {

    @Override
    public FundingCollectionResponse get(String memberId, String fundingId) {
        throw new NotFoundException();
    }

    @Override
    public PageResponse<CollectionParticipationResponse> listParticipations(String memberId, String fundingId,
            CollectionTab tab, PageQuery query) {
        throw new NotFoundException();
    }
}
