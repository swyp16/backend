package kr.moadream.funding.adapter.outbound.apick;

import kr.moadream.funding.application.port.outbound.AccountHolderPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 로컬과 mock, 테스트에서 에이픽 대신 쓴다. 실제 조회를 하지 않아 포인트가 들지 않는다.
 * 계좌 끝자리가 0000이면 계좌 없음, 9999면 조회 불가이고, 그 밖에는 예금주 {@code 홍길동}으로 확인된다.
 */
@Component
@ConditionalOnProperty(name = "app.account-holder.provider", havingValue = "fake", matchIfMissing = true)
class FakeAccountHolderAdapter implements AccountHolderPort {

    @Override
    public Outcome lookup(String bankCode, String accountNumber) {
        if (accountNumber.endsWith("0000")) {
            return Outcome.notFound();
        }
        if (accountNumber.endsWith("9999")) {
            return Outcome.unavailable();
        }
        return Outcome.verified("홍길동");
    }
}
