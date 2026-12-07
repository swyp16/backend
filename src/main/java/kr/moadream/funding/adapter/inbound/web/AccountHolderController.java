package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.funding.application.port.inbound.LookupAccountHolderUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class AccountHolderController implements AccountHolderApi {

    private final LookupAccountHolderUseCase accountHolder;

    AccountHolderController(LookupAccountHolderUseCase accountHolder) {
        this.accountHolder = accountHolder;
    }

    @Override
    public AccountHolderResponse lookup(String memberId, AccountHolderRequest request) {
        return AccountHolderResponse.from(
                accountHolder.lookup(memberId, request.bankCode(), request.accountNumber()));
    }
}
