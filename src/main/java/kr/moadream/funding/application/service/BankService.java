package kr.moadream.funding.application.service;

import java.util.List;
import kr.moadream.funding.application.port.inbound.ListBanksQuery;
import kr.moadream.funding.application.port.outbound.LoadBanksPort;
import kr.moadream.funding.domain.Bank;
import org.springframework.stereotype.Service;

@Service
class BankService implements ListBanksQuery {

    private final LoadBanksPort banks;

    BankService(LoadBanksPort banks) {
        this.banks = banks;
    }

    @Override
    public List<Bank> list() {
        return banks.loadAll();
    }
}
