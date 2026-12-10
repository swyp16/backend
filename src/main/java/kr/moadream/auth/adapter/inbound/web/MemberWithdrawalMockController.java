package kr.moadream.auth.adapter.inbound.web;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class MemberWithdrawalMockController implements MemberWithdrawalApi {

    @Override
    public void withdraw(String memberId, HttpServletResponse response) {
    }
}
