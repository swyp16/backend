package kr.moadream.auth.adapter.inbound.web;

import jakarta.servlet.http.HttpServletResponse;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class MemberWithdrawalController implements MemberWithdrawalApi {

    private final WithdrawMemberUseCase withdrawMember;
    private final AuthCookies cookies;

    MemberWithdrawalController(WithdrawMemberUseCase withdrawMember, AuthCookies cookies) {
        this.withdrawMember = withdrawMember;
        this.cookies = cookies;
    }

    @Override
    public void withdraw(String memberId, HttpServletResponse response) {
        withdrawMember.withdraw(memberId);
        cookies.clear(response);
    }
}
