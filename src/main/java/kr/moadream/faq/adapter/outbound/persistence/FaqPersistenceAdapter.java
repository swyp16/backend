package kr.moadream.faq.adapter.outbound.persistence;

import static org.jooq.impl.DSL.function;
import static org.jooq.impl.DSL.inline;
import static org.jooq.impl.DSL.name;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import kr.moadream.faq.application.port.outbound.AdminFaqPort;
import kr.moadream.faq.application.port.outbound.FaqPort;
import kr.moadream.faq.domain.Faq;
import org.jooq.DSLContext;
import org.springframework.stereotype.Component;

@Component
class FaqPersistenceAdapter implements FaqPort, AdminFaqPort {

    private static final long DISPLAY_ORDER_LOCK_KEY = 0x464151L;

    private final FaqJpaRepository repository;
    private final EntityManager entityManager;
    private final DSLContext sql;

    FaqPersistenceAdapter(FaqJpaRepository repository, EntityManager entityManager, DSLContext sql) {
        this.repository = repository;
        this.entityManager = entityManager;
        this.sql = sql;
    }

    @Override
    public List<Faq> findVisibleInDisplayOrder() {
        return repository.findAllByVisibleTrueOrderByDisplayOrderAscIdAsc().stream()
                .map(FaqJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<Faq> findAllInDisplayOrder() {
        return repository.findAllByOrderByDisplayOrderAscIdAsc().stream()
                .map(FaqJpaEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<Faq> findById(String id) {
        return Optional.ofNullable(entityManager.find(FaqJpaEntity.class, id)).map(FaqJpaEntity::toDomain);
    }

    @Override
    public Optional<Faq> findByIdForUpdate(String id) {
        return Optional.ofNullable(entityManager.find(FaqJpaEntity.class, id, LockModeType.PESSIMISTIC_WRITE))
                .map(FaqJpaEntity::toDomain);
    }

    @Override
    public int reserveNextDisplayOrder() {
        // READ COMMITTED에서 잠금이 풀린 뒤 실행되는 조회가 직전 등록의 커밋을 볼 수 있다.
        sql.select(function(name("pg_advisory_xact_lock"), String.class, inline(DISPLAY_ORDER_LOCK_KEY))).fetch();
        return repository.findFirstByOrderByDisplayOrderDesc()
                .map(last -> Math.incrementExact(last.displayOrder()))
                .orElse(0);
    }

    @Override
    public Faq insert(Faq faq) {
        FaqJpaEntity entity = new FaqJpaEntity(faq);
        entityManager.persist(entity);
        entityManager.flush();
        return entity.toDomain();
    }

    @Override
    public Faq update(Faq faq) {
        FaqJpaEntity entity = entityManager.getReference(FaqJpaEntity.class, faq.id());
        entity.apply(faq);
        entityManager.flush();
        return entity.toDomain();
    }
}
