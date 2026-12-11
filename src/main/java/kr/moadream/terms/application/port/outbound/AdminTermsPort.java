package kr.moadream.terms.application.port.outbound;

import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.terms.application.port.inbound.ReadAdminTermsUseCase.AdminTerms;
import kr.moadream.terms.domain.TermsType;

public interface AdminTermsPort {

    PageResponse<AdminTerms> search(TermsType type, PageQuery query);

    Optional<AdminTerms> findById(String id);
}
