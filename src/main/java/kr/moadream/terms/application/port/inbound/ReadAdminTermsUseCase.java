package kr.moadream.terms.application.port.inbound;

import java.time.Instant;
import java.time.LocalDate;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.terms.domain.TermsType;

/** 백오피스 약관 관리용 조회. 지난 버전도 돌려준다. */
public interface ReadAdminTermsUseCase {

    /** 종류의 버전 한 페이지. 버전 내림차순, 같으면 id 내림차순이다. 원문(content)은 null이다. */
    PageResponse<AdminTerms> search(TermsType type, PageQuery query);

    /** 원문을 포함한 버전 하나. 없으면 {@link TermsNotFoundException}. */
    AdminTerms get(String id);

    record AdminTerms(String id, TermsType type, int version, String content, LocalDate effectiveDate,
            boolean active, Instant createdAt) {
    }
}
