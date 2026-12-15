package kr.moadream.funding.adapter.inbound.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import kr.moadream.common.Policy;

public record FundingParticipationRequest(
        @NotNull @Positive Long amount,
        @Size(max = Policy.MESSAGE_MAX_LENGTH) String message) {
}
