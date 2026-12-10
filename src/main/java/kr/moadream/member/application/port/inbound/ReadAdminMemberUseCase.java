package kr.moadream.member.application.port.inbound;

import java.time.Instant;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.domain.SocialProvider;

/** 백오피스 회원 관리용 조회. 저장된 값을 검증하거나 바꾸지 않고 그대로 돌려준다. */
public interface ReadAdminMemberUseCase {

    /** 검색 조건과 상태에 맞는 회원 한 페이지. 가입 시각 최신순, 같으면 id 내림차순이다. status가 null이면 거르지 않는다. */
    PageResponse<AdminMember> search(Search search, Status status, PageQuery query);

    /** 검색 조건에 맞는 활동·탈퇴 회원 수. */
    StatusCounts countByStatus(Search search);

    /** 탈퇴 회원도 돌려준다. 없으면 404(MEMBER_NOT_FOUND)다. */
    AdminMember get(String memberId);

    enum Status { ACTIVE, WITHDRAWN }

    /** q는 앞뒤 공백을 뺀다. q가 비거나 provider가 null이면 그 조건으로 거르지 않는다. */
    record Search(String q, SocialProvider provider) {

        public Search {
            q = q == null ? "" : q.strip();
        }
    }

    record AdminMember(String id, SocialProvider provider, String name, String email, Instant joinedAt,
            Instant termsAgreedAt, Instant withdrawnAt) {
    }

    record StatusCounts(long activeCount, long withdrawnCount) {
    }
}
