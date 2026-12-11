package kr.moadream.terms.application.service;

import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.terms.application.port.inbound.ReadAdminTermsUseCase;
import kr.moadream.terms.application.port.inbound.TermsNotFoundException;
import kr.moadream.terms.application.port.outbound.AdminTermsPort;
import kr.moadream.terms.domain.TermsType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** 목록의 건수와 행을 같은 스냅샷에서 읽도록 REPEATABLE READ로 연다. */
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
class AdminTermsService implements ReadAdminTermsUseCase {

    private final AdminTermsPort terms;

    AdminTermsService(AdminTermsPort terms) {
        this.terms = terms;
    }

    @Override
    public PageResponse<AdminTerms> search(TermsType type, PageQuery query) {
        return terms.search(type, query);
    }

    @Override
    public AdminTerms get(String id) {
        return terms.findById(id).orElseThrow(TermsNotFoundException::new);
    }
}
