package kr.moadream.terms.application.port.inbound;

import java.util.List;
import kr.moadream.terms.domain.Terms;

public interface GetTermsQuery {

    /** 종류마다 지금 쓰는 버전 하나씩, 종류 순서대로. 등록되지 않은 종류는 빠진다. */
    List<Terms> listActive();

    /** 없는 종류이거나 지금 쓰는 버전이 없으면 {@link TermsNotFoundException}. */
    Terms getActive(String type);
}
