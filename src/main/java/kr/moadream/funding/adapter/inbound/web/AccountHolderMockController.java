package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.domain.AccountHolderResult;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class AccountHolderMockController implements AccountHolderApi {

    @Override
    public AccountHolderResponse lookup(String memberId, AccountHolderRequest request) {
        if (request.accountNumber().endsWith("0000")) {
            return new AccountHolderResponse(AccountHolderResult.NOT_FOUND, null, null);
        }
        if (request.accountNumber().endsWith("9999")) {
            return new AccountHolderResponse(AccountHolderResult.UNAVAILABLE, null, null);
        }
        return new AccountHolderResponse(AccountHolderResult.VERIFIED, "홍길동", "V1StGXR8Z5jd");
    }
}
