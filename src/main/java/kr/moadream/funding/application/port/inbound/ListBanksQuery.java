package kr.moadream.funding.application.port.inbound;

import java.util.List;
import kr.moadream.funding.domain.Bank;

public interface ListBanksQuery {

    /** 받을 계좌로 고를 수 있는 금융기관. 화면에 보여 줄 순서다. */
    List<Bank> list();
}
