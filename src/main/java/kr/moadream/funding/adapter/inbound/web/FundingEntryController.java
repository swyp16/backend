package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.EnterFundingLinkUseCase;
import kr.moadream.funding.application.port.inbound.SubmitParticipationCodeUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class FundingEntryController implements FundingEntryApi {

    private final EnterFundingLinkUseCase linkEntry;
    private final SubmitParticipationCodeUseCase codeEntry;

    FundingEntryController(EnterFundingLinkUseCase linkEntry, SubmitParticipationCodeUseCase codeEntry) {
        this.linkEntry = linkEntry;
        this.codeEntry = codeEntry;
    }

    @Override
    public FundingLinkEntryResponse enterLink(String memberId, String fundingId) {
        return FundingLinkEntryResponse.from(linkEntry.enter(memberId, fundingId));
    }

    @Override
    public ParticipationCodeResponse submitCode(String memberId, ParticipationCodeRequest request) {
        return ParticipationCodeResponse.from(codeEntry.submit(memberId, request.code(), request.fundingId()));
    }
}
