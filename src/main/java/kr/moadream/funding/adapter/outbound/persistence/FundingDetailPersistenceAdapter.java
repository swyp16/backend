package kr.moadream.funding.adapter.outbound.persistence;

import static kr.moadream.jooq.Tables.FUNDINGS;
import static kr.moadream.jooq.Tables.FUNDING_ITEMS;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import kr.moadream.funding.application.port.outbound.LoadFundingDetailPort;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

@Component
class FundingDetailPersistenceAdapter implements LoadFundingDetailPort {

    private final DSLContext sql;

    FundingDetailPersistenceAdapter(DSLContext sql) {
        this.sql = sql;
    }

    @Override
    public Optional<Funding> findFunding(String fundingId) {
        return sql.select(FUNDINGS.OWNER_ID, FUNDINGS.TYPE, FUNDINGS.RECIPIENT_NAME, FUNDINGS.GOAL_AMOUNT,
                        FUNDINGS.END_DATE, FUNDINGS.DEADLINE_AT, FUNDINGS.STATUS, FUNDINGS.CANCELED_AT)
                .from(FUNDINGS)
                .where(FUNDINGS.ID.eq(fundingId))
                .fetchOptional(row -> {
                    OffsetDateTime canceledAt = row.value8();
                    return new Funding(row.value1(), FundingType.valueOf(row.value2()), row.value3(), row.value4(),
                            row.value5(), row.value6().toInstant(), FundingStatus.valueOf(row.value7()),
                            canceledAt == null ? null : canceledAt.toInstant());
                });
    }

    @Override
    public List<Item> findItems(String fundingId) {
        return sql.select(FUNDING_ITEMS.NAME, FUNDING_ITEMS.PRICE, FUNDING_ITEMS.STORE_NAME,
                        FUNDING_ITEMS.URL, FUNDING_ITEMS.IMAGE_KEY)
                .from(FUNDING_ITEMS)
                .where(FUNDING_ITEMS.FUNDING_ID.eq(fundingId))
                .orderBy(FUNDING_ITEMS.POSITION.asc())
                .fetch(row -> new Item(row.value1(), row.value2(), row.value3(), row.value4(), row.value5()));
    }
}
