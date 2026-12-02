package kr.moadream.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kr.moadream.member.MemberService;

record SignupRequest(
        @NotBlank @Size(max = MemberService.NAME_MAX_LENGTH) String name,
        @AssertTrue boolean termsAgreed,
        @AssertTrue boolean privacyAgreed) {
}
