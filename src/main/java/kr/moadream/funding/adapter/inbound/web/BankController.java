package kr.moadream.funding.adapter.inbound.web;

import java.util.List;
import kr.moadream.funding.application.port.inbound.ListBanksQuery;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class BankController implements BankApi {

    private final ListBanksQuery banks;

    BankController(ListBanksQuery banks) {
        this.banks = banks;
    }

    @Override
    public List<BankResponse> list() {
        return banks.list().stream().map(bank -> new BankResponse(bank.code(), bank.name())).toList();
    }
}
