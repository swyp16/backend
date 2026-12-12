package kr.moadream.funding.adapter.inbound.web;

import java.util.Map;
import java.util.Objects;
import kr.moadream.common.Policy;
import kr.moadream.funding.application.port.inbound.ParticipationCodeInvalidException;
import kr.moadream.funding.application.port.inbound.ParticipationCodeLockedException;
import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.LinkEntryResult;
import kr.moadream.funding.domain.ParticipationCode;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class FundingEntryMockController implements FundingEntryApi {

    private static final Map<String, FundingLinkEntryResponse> LINKS = Map.of(
            "Mock0Fund001", new FundingLinkEntryResponse("Mock0Fund001", LinkEntryResult.DETAIL,
                    FundingRole.OWNER, FundingStatus.IN_PROGRESS),
            "Mock0Fund002", new FundingLinkEntryResponse("Mock0Fund002", LinkEntryResult.DETAIL,
                    FundingRole.GUEST, FundingStatus.IN_PROGRESS),
            "Mock0Fund012", new FundingLinkEntryResponse("Mock0Fund012", LinkEntryResult.PARTICIPATION_CLOSED,
                    FundingRole.GUEST, FundingStatus.PARTICIPATION_CLOSED),
            "Mock0Fund006", new FundingLinkEntryResponse("Mock0Fund006", LinkEntryResult.ENDED_DETAIL,
                    FundingRole.GUEST, FundingStatus.ACHIEVED));

    private static final Map<String, ParticipationCodeResponse> CODES = Map.of(
            "MOA001", new ParticipationCodeResponse("Mock0Fund002", CodeEntryResult.DETAIL,
                    FundingRole.GUEST, FundingStatus.IN_PROGRESS),
            "MOA002", new ParticipationCodeResponse("Mock0Fund012", CodeEntryResult.PARTICIPATION_CLOSED,
                    FundingRole.GUEST, FundingStatus.PARTICIPATION_CLOSED),
            "MOA003", new ParticipationCodeResponse("Mock0Fund006", CodeEntryResult.CLOSED,
                    FundingRole.GUEST, FundingStatus.ACHIEVED));

    private static final String LOCKED_CODE = "LOCKED";

    @Override
    public FundingLinkEntryResponse enterLink(String memberId, String fundingId) {
        FundingLinkEntryResponse entry = LINKS.get(fundingId);
        return entry != null ? entry
                : new FundingLinkEntryResponse(null, LinkEntryResult.CODE_REQUIRED, null, null);
    }

    @Override
    public ParticipationCodeResponse submitCode(String memberId, ParticipationCodeRequest request) {
        String code = ParticipationCode.normalize(request.code()).orElseThrow(ParticipationCodeInvalidException::new);
        if (code.equals(LOCKED_CODE)) {
            throw new ParticipationCodeLockedException(Policy.PARTICIPATION_CODE_LOCK);
        }
        ParticipationCodeResponse response = CODES.get(code);
        if (response == null
                || (request.fundingId() != null && !Objects.equals(request.fundingId(), response.fundingId()))) {
            throw new ParticipationCodeInvalidException();
        }
        return response;
    }
}
