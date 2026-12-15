package kr.moadream.funding.adapter.outbound.persistence;

import static kr.moadream.jooq.tables.Fundings.FUNDINGS;

import java.util.Optional;
import kr.moadream.funding.application.port.outbound.FundingEntrySnapshot;
import kr.moadream.funding.application.port.outbound.FundingParticipationPort;
import kr.moadream.funding.application.port.outbound.LoadFundingEntryPort;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

@Component
class FundingEntryPersistenceAdapter implements LoadFundingEntryPort {

    private final DSLContext dsl;

    private final FundingParticipationPort participations;

    FundingEntryPersistenceAdapter(DSLContext dsl, FundingParticipationPort participations) {
        this.dsl = dsl;
        this.participations = participations;
    }

    @Override
    public Optional<FundingEntrySnapshot> findById(String fundingId) {
        return find(FUNDINGS.ID.eq(fundingId));
    }

    @Override
    public Optional<AccessTarget> findAccessTarget(String fundingId) {
        return dsl.select(FUNDINGS.ID, FUNDINGS.OWNER_ID, FUNDINGS.TYPE)
                .from(FUNDINGS)
                .where(FUNDINGS.ID.eq(fundingId))
                .fetchOptional(row -> new AccessTarget(row.value1(), row.value2(), FundingType.valueOf(row.value3())));
    }

    @Override
    public Optional<FundingEntrySnapshot> findByParticipationCode(String code) {
        return find(FUNDINGS.PARTICIPATION_CODE.eq(code));
    }

    private Optional<FundingEntrySnapshot> find(Condition condition) {
        return dsl.select(FUNDINGS.ID, FUNDINGS.OWNER_ID, FUNDINGS.TYPE, FUNDINGS.STATUS,
                        FUNDINGS.GOAL_AMOUNT, FUNDINGS.END_DATE)
                .from(FUNDINGS)
                .where(condition)
                .fetchOptional().map(row -> new FundingEntrySnapshot(row.value1(), row.value2(),
                        FundingType.valueOf(row.value3()), FundingStatus.valueOf(row.value4()),
                        row.value5(), row.value6(), participations.findAll(row.value1())));
    }
}
