package kr.moadream.auth.adapter.in.web;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kr.moadream.member.application.port.in.JoinMemberUseCase;

record SignupRequest(
        @NotBlank @Size(max = JoinMemberUseCase.NAME_MAX_LENGTH) String name,
        @AssertTrue boolean termsAgreed,
        @AssertTrue boolean privacyAgreed) {
}
