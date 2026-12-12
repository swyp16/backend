package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.common.NotFoundException;
import kr.moadream.funding.application.port.inbound.EnterFundingLinkUseCase;
import kr.moadream.funding.application.port.inbound.SubmitParticipationCodeUseCase;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * 펀딩 저장 기능(14-58)이 들어오기 전까지 유스케이스 빈이 없어 404를 준다(ADR 0038).
 * FundingEntryService 가 빈으로 등록되면 이 컨트롤러가 그대로 부른다. 그때 ObjectProvider 를 걷어내고 직접 받는다.
 */
@RestController
@Profile("!mock")
class FundingEntryController implements FundingEntryApi {

    private final ObjectProvider<EnterFundingLinkUseCase> linkEntry;
    private final ObjectProvider<SubmitParticipationCodeUseCase> codeEntry;

    FundingEntryController(ObjectProvider<EnterFundingLinkUseCase> linkEntry,
            ObjectProvider<SubmitParticipationCodeUseCase> codeEntry) {
        this.linkEntry = linkEntry;
        this.codeEntry = codeEntry;
    }

    @Override
    public FundingLinkEntryResponse enterLink(String memberId, String fundingId) {
        EnterFundingLinkUseCase useCase = linkEntry.getIfAvailable();
        if (useCase == null) {
            throw new NotFoundException();
        }
        return FundingLinkEntryResponse.from(useCase.enter(memberId, fundingId));
    }

    @Override
    public ParticipationCodeResponse submitCode(String memberId, ParticipationCodeRequest request) {
        SubmitParticipationCodeUseCase useCase = codeEntry.getIfAvailable();
        if (useCase == null) {
            throw new NotFoundException();
        }
        return ParticipationCodeResponse.from(useCase.submit(memberId, request.code(), request.fundingId()));
    }
}
