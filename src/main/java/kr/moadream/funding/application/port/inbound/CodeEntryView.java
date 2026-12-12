package kr.moadream.funding.application.port.inbound;

import kr.moadream.funding.domain.CodeEntryResult;
import kr.moadream.funding.domain.FundingRole;
import kr.moadream.funding.domain.FundingStatus;

public record CodeEntryView(String fundingId, CodeEntryResult result, FundingRole role, FundingStatus status) {
}
