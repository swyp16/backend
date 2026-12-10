package kr.moadream.terms.adapter.inbound.web;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import kr.moadream.terms.application.port.inbound.RegisterTermsUseCase;
import kr.moadream.terms.domain.TermsType;

record TermsAdminRequest(
        @NotNull TermsType type,
        @NotBlank @Size(max = RegisterTermsUseCase.CONTENT_MAX_LENGTH)
        @Pattern(regexp = "[^\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]*", message = "줄바꿈·탭 밖의 제어문자는 쓸 수 없습니다.")
        String content,
        @NotNull LocalDate effectiveDate) {

    @AssertTrue(message = "시행일의 연도는 1~9999여야 합니다.")
    public boolean isEffectiveDateInRange() {
        return effectiveDate == null || (effectiveDate.getYear() >= 1 && effectiveDate.getYear() <= 9999);
    }
}
