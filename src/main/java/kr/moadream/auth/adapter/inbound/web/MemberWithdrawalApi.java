package kr.moadream.auth.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import kr.moadream.common.LoginMemberId;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "회원")
@RequestMapping("/v1/members")
public interface MemberWithdrawalApi {

    @Operation(summary = "탈퇴", description = "탈퇴시키고 로그아웃한다. 이름은 '탈퇴한 사용자'로 바뀌고 이메일과 소셜 계정 연결이 지워진다. "
            + "위시리스트에 담은 상품도 지워진다. 참여 금액과 메시지는 남는다. 이미 탈퇴했으면 아무것도 바꾸지 않고 로그아웃만 한다.")
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(@LoginMemberId String memberId, HttpServletResponse response);
}
