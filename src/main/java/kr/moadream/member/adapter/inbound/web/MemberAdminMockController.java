package kr.moadream.member.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase;
import kr.moadream.member.domain.SocialProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("mock")
class MemberAdminMockController implements MemberAdminApi {

    private static final Instant JOINED_AT = Instant.parse("2026-12-02T01:00:00Z");
    private static final MemberAdminResponse YUNA = new MemberAdminResponse("Mock0Member1", SocialProvider.KAKAO,
            "김유나", "yuna@example.com", JOINED_AT, JOINED_AT, null);

    @Override
    public PageResponse<MemberAdminResponse> search(PageQuery query, String q, SocialProvider provider,
            ReadAdminMemberUseCase.Status status) {
        return PageResponse.of(query.page() == 0 ? List.of(YUNA) : List.of(), query, 1);
    }

    @Override
    public MemberAdminCountsResponse counts(String q, SocialProvider provider) {
        return new MemberAdminCountsResponse(1, 0);
    }

    @Override
    public MemberAdminResponse get(String id) {
        return YUNA;
    }

    @Override
    public void withdraw(String id) {
    }
}
