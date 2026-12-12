package kr.moadream.funding.application.port.outbound;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Item;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Result;
import kr.moadream.funding.domain.AccountHolderLookup;
import kr.moadream.funding.domain.FundingType;

public interface FundingOpeningPort {

    Optional<Opened> findOpened(String memberId, String lookupId);

    AccountHolderLookup consumeLookup(String memberId, String lookupId, Instant now);

    Result save(Draft draft, List<Item> items);

    record Opened(String requestFingerprint, Result result) {
    }

    record Draft(String ownerId, String lookupId, String requestFingerprint, FundingType type,
            String recipientName, long goalAmount, LocalDate endDate, Instant deadlineAt,
            AccountHolderLookup account, String participationCode, String giftToken) {
    }

    class ParticipationCodeCollision extends RuntimeException {
    }
}
