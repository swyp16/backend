package kr.moadream.member.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag(name = "회원")
@RequestMapping("/v1/members")
public interface MemberApi {

    @Operation(summary = "내 정보 조회", description = "탈퇴한 회원이면 404다.")
    @GetMapping("/me")
    MemberResponse getMe(@LoginMemberId String memberId);

    @Operation(summary = "내 이름 수정", description = "이름만 바꾼다. 받는 길이는 앞뒤 공백을 포함해 20자까지이고,"
            + " 앞뒤 공백을 빼고 저장한다. 비었거나 제어문자·줄 구분 문자·짝 없는 서로게이트·글자 방향 제어문자가 있거나 보이는 글자가 없으면 400이다."
            + " 탈퇴한 회원이면 404다.")
    @PatchMapping("/me")
    MemberResponse updateMe(@LoginMemberId String memberId, @Valid @RequestBody UpdateMemberRequest body);
}
