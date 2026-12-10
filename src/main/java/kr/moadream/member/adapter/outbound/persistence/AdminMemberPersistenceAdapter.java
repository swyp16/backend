package kr.moadream.member.adapter.outbound.persistence;

import static kr.moadream.jooq.Tables.MEMBERS;
import static org.jooq.impl.DSL.count;
import static org.jooq.impl.DSL.noCondition;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.jooq.tables.records.MembersRecord;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.AdminMember;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Search;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Status;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.StatusCounts;
import kr.moadream.member.application.port.outbound.AdminMemberPort;
import kr.moadream.member.domain.SocialProvider;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

/** 가입 시각까지 읽고 저장된 이름을 검증하거나 다듬지 않도록 엔티티 대신 jOOQ로 읽는다. */
@Component
class AdminMemberPersistenceAdapter implements AdminMemberPort {

    private final DSLContext sql;

    AdminMemberPersistenceAdapter(DSLContext sql) {
        this.sql = sql;
    }

    @Override
    public PageResponse<AdminMember> search(Search search, Status status, PageQuery query) {
        Condition condition = matching(search);
        if (status != null) {
            condition = condition.and(status == Status.ACTIVE
                    ? MEMBERS.WITHDRAWN_AT.isNull() : MEMBERS.WITHDRAWN_AT.isNotNull());
        }
        long totalCount = sql.fetchCount(MEMBERS, condition);
        List<AdminMember> items = sql.selectFrom(MEMBERS)
                .where(condition)
                .orderBy(MEMBERS.CREATED_AT.desc(), MEMBERS.ID.desc())
                .limit(query.size())
                .offset(query.offset())
                .fetch(AdminMemberPersistenceAdapter::toAdminMember);
        return PageResponse.of(items, query, totalCount);
    }

    @Override
    public StatusCounts countByStatus(Search search) {
        var counts = sql.select(count().filterWhere(MEMBERS.WITHDRAWN_AT.isNull()),
                        count().filterWhere(MEMBERS.WITHDRAWN_AT.isNotNull()))
                .from(MEMBERS)
                .where(matching(search))
                .fetchSingle();
        return new StatusCounts(counts.value1(), counts.value2());
    }

    @Override
    public Optional<AdminMember> findById(String id) {
        return sql.selectFrom(MEMBERS)
                .where(MEMBERS.ID.eq(id))
                .fetchOptional(AdminMemberPersistenceAdapter::toAdminMember);
    }

    // contains*는 값의 %, _, 이스케이프 문자를 글자 그대로 찾는다.
    private static Condition matching(Search search) {
        Condition condition = noCondition();
        if (!search.q().isEmpty()) {
            condition = MEMBERS.NAME.containsIgnoreCase(search.q())
                    .or(MEMBERS.EMAIL.containsIgnoreCase(search.q()))
                    .or(MEMBERS.ID.eq(search.q()));
        }
        if (search.provider() != null) {
            condition = condition.and(MEMBERS.PROVIDER.eq(search.provider().name()));
        }
        return condition;
    }

    private static AdminMember toAdminMember(MembersRecord row) {
        return new AdminMember(row.getId(), SocialProvider.valueOf(row.getProvider()), row.getName(), row.getEmail(),
                instant(row.getCreatedAt()), instant(row.getTermsAgreedAt()), instant(row.getWithdrawnAt()));
    }

    private static Instant instant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }
}
