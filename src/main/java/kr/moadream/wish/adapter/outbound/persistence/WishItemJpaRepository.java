package kr.moadream.wish.adapter.outbound.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface WishItemJpaRepository extends JpaRepository<WishItemJpaEntity, String> {

    long countByMemberId(String memberId);
}
