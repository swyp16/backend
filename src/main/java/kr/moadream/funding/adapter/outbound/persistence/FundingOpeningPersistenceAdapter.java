package kr.moadream.funding.adapter.outbound.persistence;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import kr.moadream.common.NotFoundException;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Item;
import kr.moadream.funding.application.port.inbound.OpenFundingUseCase.Result;
import kr.moadream.funding.application.port.outbound.FundingOpeningPort;
import kr.moadream.funding.domain.AccountHolderLookup;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
class FundingOpeningPersistenceAdapter implements FundingOpeningPort {

    private final FundingJpaRepository fundings;
    private final AccountHolderLookupJpaRepository lookups;
    private final EntityManager entityManager;

    FundingOpeningPersistenceAdapter(FundingJpaRepository fundings, AccountHolderLookupJpaRepository lookups,
            EntityManager entityManager) {
        this.fundings = fundings;
        this.lookups = lookups;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<Opened> findOpened(String memberId, String lookupId) {
        return fundings.findByOwnerIdAndLookupId(memberId, lookupId).map(FundingJpaEntity::opened);
    }

    @Override
    public AccountHolderLookup consumeLookup(String memberId, String lookupId, Instant now) {
        return lookups.findByIdAndMemberId(lookupId, memberId)
                .orElseThrow(NotFoundException::new).consume(now);
    }

    @Override
    public Result save(Draft draft, List<Item> items) {
        FundingJpaEntity funding;
        try {
            funding = fundings.saveAndFlush(new FundingJpaEntity(draft));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && "uq_fundings_participation_code".equals(violation.getConstraintName())) {
                throw new ParticipationCodeCollision();
            }
            throw e;
        }
        for (int position = 0; position < items.size(); position++) {
            entityManager.persist(new FundingItemJpaEntity(funding.getId(), position, items.get(position)));
        }
        return funding.result();
    }
}
