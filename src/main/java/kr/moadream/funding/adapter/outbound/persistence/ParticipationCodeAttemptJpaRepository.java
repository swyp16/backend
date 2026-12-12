package kr.moadream.funding.adapter.outbound.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface ParticipationCodeAttemptJpaRepository extends JpaRepository<ParticipationCodeAttemptJpaEntity, String> {

    Optional<ParticipationCodeAttemptJpaEntity> findByMemberId(String memberId);

    void deleteByMemberId(String memberId);
}
