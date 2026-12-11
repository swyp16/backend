package kr.moadream.terms.adapter.outbound.persistence;

import static kr.moadream.jooq.Tables.TERMS;

import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.terms.application.port.inbound.ReadAdminTermsUseCase.AdminTerms;
import kr.moadream.terms.application.port.outbound.AdminTermsPort;
import kr.moadream.terms.domain.TermsType;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Component;

/** 등록 시각까지 읽고, 목록은 원문을 빼고 읽도록 엔티티 대신 jOOQ로 읽는다. */
@Component
class AdminTermsPersistenceAdapter implements AdminTermsPort {

    private final DSLContext sql;

    AdminTermsPersistenceAdapter(DSLContext sql) {
        this.sql = sql;
    }

    @Override
    public PageResponse<AdminTerms> search(TermsType type, PageQuery query) {
        var condition = TERMS.TYPE.eq(type.name());
        long totalCount = sql.fetchCount(TERMS, condition);
        List<AdminTerms> items = sql.select(TERMS.ID, TERMS.TYPE, TERMS.VERSION, TERMS.EFFECTIVE_DATE, TERMS.ACTIVE,
                        TERMS.CREATED_AT)
                .from(TERMS)
                .where(condition)
                .orderBy(TERMS.VERSION.desc(), TERMS.ID.desc())
                .limit(query.size())
                .offset(query.offset())
                .fetch(row -> toAdminTerms(row, null));
        return PageResponse.of(items, query, totalCount);
    }

    @Override
    public Optional<AdminTerms> findById(String id) {
        return sql.selectFrom(TERMS)
                .where(TERMS.ID.eq(id))
                .fetchOptional(row -> toAdminTerms(row, row.getContent()));
    }

    private static AdminTerms toAdminTerms(Record row, String content) {
        return new AdminTerms(row.get(TERMS.ID), TermsType.valueOf(row.get(TERMS.TYPE)), row.get(TERMS.VERSION),
                content, row.get(TERMS.EFFECTIVE_DATE), row.get(TERMS.ACTIVE), row.get(TERMS.CREATED_AT).toInstant());
    }
}
