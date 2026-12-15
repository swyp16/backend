package kr.moadream.funding.adapter.outbound.persistence;

import static kr.moadream.jooq.tables.Fundings.FUNDINGS;

import java.util.List;
import java.util.Optional;
import kr.moadream.funding.application.port.outbound.FundingEntrySnapshot;
import kr.moadream.funding.application.port.outbound.LoadFundingEntryPort;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

@Component
class FundingEntryPersistenceAdapter implements LoadFundingEntryPort {

    private final DSLContext dsl;

    FundingEntryPersistenceAdapter(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public Optional<FundingEntrySnapshot> findById(String fundingId) {
        return find(FUNDINGS.ID.eq(fundingId));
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
                // 참여 내역을 저장하는 테이블이 추가되면 실제 입금 상태를 함께 읽는다.
                .fetchOptional(row -> new FundingEntrySnapshot(row.value1(), row.value2(),
                        FundingType.valueOf(row.value3()), FundingStatus.valueOf(row.value4()),
                        row.value5(), row.value6(), List.of()));
    }
}
