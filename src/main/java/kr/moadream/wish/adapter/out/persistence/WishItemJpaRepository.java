package kr.moadream.wish.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface WishItemJpaRepository extends JpaRepository<WishItemJpaEntity, String> {

    List<WishItemJpaEntity> findAllByMemberIdOrderByCreatedAtDescIdDesc(String memberId);
}
