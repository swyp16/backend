package kr.moadream.auth.adapter.inbound.web;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;

record SignupRequest(
        @NotBlank @Size(max = JoinMemberUseCase.NAME_MAX_LENGTH) String name,
        @AssertTrue boolean termsAgreed,
        @AssertTrue boolean privacyAgreed) {
}
