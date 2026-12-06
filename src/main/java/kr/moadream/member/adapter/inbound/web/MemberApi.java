package kr.moadream.member.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kr.moadream.common.LoginMemberId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "회원")
@RequestMapping("/v1/members")
public interface MemberApi {

    @Operation(summary = "내 정보 조회")
    @GetMapping("/me")
    MemberResponse getMe(@LoginMemberId String memberId);
}
