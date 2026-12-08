package kr.moadream.funding.application.port.outbound;

import java.util.List;
import kr.moadream.funding.domain.Bank;

public interface LoadBanksPort {

    /** 화면에 보여 줄 순서로 준다. */
    List<Bank> loadAll();

    boolean exists(String code);
}
