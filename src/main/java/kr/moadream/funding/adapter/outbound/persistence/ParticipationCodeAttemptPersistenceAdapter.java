package kr.moadream.funding.adapter.outbound.persistence;

import kr.moadream.funding.application.port.outbound.ParticipationCodeAttemptPort;
import kr.moadream.funding.domain.ParticipationCodeAttempt;
import org.springframework.stereotype.Component;

@Component
class ParticipationCodeAttemptPersistenceAdapter implements ParticipationCodeAttemptPort {

    private final ParticipationCodeAttemptJpaRepository repository;

    ParticipationCodeAttemptPersistenceAdapter(ParticipationCodeAttemptJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public ParticipationCodeAttempt load(String memberId) {
        return repository.findByMemberId(memberId)
                .map(ParticipationCodeAttemptJpaEntity::toDomain)
                .orElse(ParticipationCodeAttempt.NONE);
    }

    @Override
    public void save(String memberId, ParticipationCodeAttempt attempt) {
        ParticipationCodeAttemptJpaEntity entity = repository.findByMemberId(memberId)
                .orElseGet(() -> new ParticipationCodeAttemptJpaEntity(memberId));
        entity.update(attempt);
        repository.save(entity);
    }

    @Override
    public void deleteAllOfMember(String memberId) {
        repository.deleteByMemberId(memberId);
    }
}
