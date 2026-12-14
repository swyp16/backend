package kr.moadream.funding.adapter.inbound.web;

import kr.moadream.common.NotFoundException;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/**
 * 참여 테이블(14-65)이 들어오기 전까지 계약만 보이고 404를 준다(ADR 0038).
 * 구현할 때는 쓰기 전에 LockMemberUseCase.lockActive 로 회원 행을 잠그고, 탈퇴한 회원이면 MemberNotFoundException 을 던진다.
 */
@RestController
@Profile("!mock")
class DepositStatusController implements DepositStatusApi {

    @Override
    public ChangeDepositStatusResponse change(String memberId, String fundingId, String participationId,
            ChangeDepositStatusRequest request) {
        throw new NotFoundException();
    }
}
