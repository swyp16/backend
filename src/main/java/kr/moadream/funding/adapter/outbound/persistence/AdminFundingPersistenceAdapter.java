package kr.moadream.funding.adapter.outbound.persistence;

import static kr.moadream.jooq.Tables.FUNDINGS;
import static kr.moadream.jooq.Tables.FUNDING_ITEMS;
import static org.jooq.impl.DSL.falseCondition;
import static org.jooq.impl.DSL.noCondition;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Item;
import kr.moadream.funding.application.port.inbound.ReadAdminFundingUseCase.Search;
import kr.moadream.funding.application.port.outbound.AdminFundingPort;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import kr.moadream.jooq.tables.records.FundingsRecord;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

/**
 * 목록과 상품은 jOOQ로 읽는다. 상세의 계좌번호와 예금주는 암호화해 저장하므로(ADR 0026) 엔티티로 읽어 복호화한다.
 */
@Component
class AdminFundingPersistenceAdapter implements AdminFundingPort {

    private static final List<String> FINAL_STATUSES = List.of(FundingStatus.ACHIEVED.name(),
            FundingStatus.FAILED.name(), FundingStatus.CANCELED.name());

    private final DSLContext sql;
    private final FundingJpaRepository fundings;

    AdminFundingPersistenceAdapter(DSLContext sql, FundingJpaRepository fundings) {
        this.sql = sql;
        this.fundings = fundings;
    }

    @Override
    public PageResponse<Stored> search(Search search, Instant now, PageQuery query) {
        Condition condition = matching(search, now.atOffset(ZoneOffset.UTC));
        long totalCount = sql.fetchCount(FUNDINGS, condition);
        List<Stored> items = sql.selectFrom(FUNDINGS)
                .where(condition)
                .orderBy(FUNDINGS.CREATED_AT.desc(), FUNDINGS.ID.desc())
                .limit(query.size())
                .offset(query.offset())
                .fetch(AdminFundingPersistenceAdapter::toStored);
        return PageResponse.of(items, query, totalCount);
    }

    @Override
    public Optional<StoredDetail> findById(String fundingId) {
        return fundings.findById(fundingId).map(funding -> funding.adminDetail(sql
                .select(FUNDING_ITEMS.NAME, FUNDING_ITEMS.PRICE, FUNDING_ITEMS.STORE_NAME, FUNDING_ITEMS.URL)
                .from(FUNDING_ITEMS)
                .where(FUNDING_ITEMS.FUNDING_ID.eq(fundingId))
                .orderBy(FUNDING_ITEMS.POSITION)
                .fetch(row -> new Item(row.value1(), row.value2(), row.value3(), row.value4()))));
    }

    // contains*는 값의 %, _, 이스케이프 문자를 글자 그대로 찾는다.
    private static Condition matching(Search search, OffsetDateTime now) {
        Condition condition = noCondition();
        if (!search.q().isEmpty()) {
            condition = FUNDINGS.ID.eq(search.q())
                    .or(FUNDINGS.PARTICIPATION_CODE.eq(search.q()))
                    .or(FUNDINGS.RECIPIENT_NAME.containsIgnoreCase(search.q()));
        }
        if (search.status() != null) {
            condition = condition.and(hasStatus(search.status(), now));
        }
        if (search.type() != null) {
            condition = condition.and(FUNDINGS.TYPE.eq(search.type().name()));
        }
        if (!search.ownerId().isEmpty()) {
            condition = condition.and(FUNDINGS.OWNER_ID.eq(search.ownerId()));
        }
        return condition;
    }

    /**
     * 진행 중과 실패는 저장하지 않고 마감 시각으로 정해지므로(ADR 0030) 조건으로 푼다.
     * 참여 마감은 참여 내역으로 계산하는 상태라 참여 테이블(14-65)이 들어오기 전까지 맞는 행이 없다.
     */
    private static Condition hasStatus(FundingStatus status, OffsetDateTime now) {
        Condition notEnded = FUNDINGS.STATUS.notIn(FINAL_STATUSES);
        return switch (status) {
            case IN_PROGRESS -> notEnded.and(FUNDINGS.DEADLINE_AT.gt(now));
            case FAILED -> FUNDINGS.STATUS.eq(status.name()).or(notEnded.and(FUNDINGS.DEADLINE_AT.le(now)));
            case ACHIEVED, CANCELED -> FUNDINGS.STATUS.eq(status.name());
            case PARTICIPATION_CLOSED -> falseCondition();
        };
    }

    private static Stored toStored(FundingsRecord row) {
        return new Stored(row.getId(), FundingType.valueOf(row.getType()), FundingStatus.valueOf(row.getStatus()),
                row.getRecipientName(), row.getOwnerId(), row.getGoalAmount(), row.getEndDate(),
                row.getDeadlineAt().toInstant(), row.getCreatedAt().toInstant());
    }
}
