package kr.moadream.funding.adapter.outbound.apick;

import static org.assertj.core.api.Assertions.assertThat;

import kr.moadream.funding.application.port.outbound.AccountHolderPort.Outcome;
import org.junit.jupiter.api.Test;

class FakeAccountHolderAdapterTest {

    private final FakeAccountHolderAdapter adapter = new FakeAccountHolderAdapter();

    @Test
    void 끝자리로_결과를_정한다() {
        assertThat(adapter.lookup("004", "1234560000")).isEqualTo(Outcome.notFound());
        assertThat(adapter.lookup("004", "1234569999")).isEqualTo(Outcome.unavailable());
        assertThat(adapter.lookup("004", "1234567890")).isEqualTo(Outcome.verified("홍길동"));
    }
}
