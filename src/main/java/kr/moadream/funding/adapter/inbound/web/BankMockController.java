package kr.moadream.funding.adapter.inbound.web;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class BankMockController implements BankApi {

    @Override
    public List<BankResponse> list() {
        return List.of(
                new BankResponse("088", "신한은행"),
                new BankResponse("004", "KB국민은행"),
                new BankResponse("003", "IBK기업은행"),
                new BankResponse("011", "NH농협은행"),
                new BankResponse("020", "우리은행"),
                new BankResponse("081", "하나은행"),
                new BankResponse("090", "카카오뱅크"),
                new BankResponse("089", "케이뱅크"),
                new BankResponse("092", "토스뱅크"),
                new BankResponse("050", "저축은행"));
    }
}
