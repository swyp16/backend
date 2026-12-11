package kr.moadream.auth.adapter.outbound.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.Optional;
import java.util.function.BiFunction;
import kr.moadream.auth.application.port.outbound.RefreshTokenPort;
import kr.moadream.auth.domain.RefreshToken;
import org.springframework.stereotype.Component;

@Component
class RefreshTokenPersistenceAdapter implements RefreshTokenPort {

    private final RefreshTokenJpaRepository tokens;
    private final EntityManager entityManager;

    RefreshTokenPersistenceAdapter(RefreshTokenJpaRepository tokens, EntityManager entityManager) {
        this.tokens = tokens;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return tokens.findByTokenHash(tokenHash).map(RefreshTokenJpaEntity::toDomain);
    }

    @Override
    public Optional<Owner> findOwnerByHash(String tokenHash) {
        return tokens.findOwnerByTokenHash(tokenHash).map(view -> new Owner(view.getMemberId(), view.getFamilyId()));
    }

    @Override
    public void save(RefreshToken token) {
        if (token.id() == null) {
            tokens.save(RefreshTokenJpaEntity.from(token));
            return;
        }
        tokens.findById(token.id()).ifPresent(entity -> entity.rotatedAt(token.rotatedAt()));
    }

    @Override
    public void deleteFamily(String familyId) {
        delete((builder, token) -> builder.equal(token.get("familyId"), familyId));
    }

    @Override
    public void deleteExpired(String memberId, Instant now) {
        delete((builder, token) -> builder.and(builder.equal(token.get("memberId"), memberId),
                builder.lessThan(token.<Instant>get("expiresAt"), now)));
    }

    @Override
    public void deleteAllOfMember(String memberId) {
        delete((builder, token) -> builder.equal(token.get("memberId"), memberId));
    }

    /** 지울 행 수만큼 바인드 파라미터를 쓰지 않게 조건 한 문장으로 지운다. */
    private void delete(BiFunction<CriteriaBuilder, Root<RefreshTokenJpaEntity>, Predicate> condition) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaDelete<RefreshTokenJpaEntity> delete = builder.createCriteriaDelete(RefreshTokenJpaEntity.class);
        Root<RefreshTokenJpaEntity> token = delete.from(RefreshTokenJpaEntity.class);
        entityManager.createQuery(delete.where(condition.apply(builder, token))).executeUpdate();
    }
}
