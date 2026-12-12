package kr.moadream.support.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kr.moadream.common.Policy;
import kr.moadream.support.domain.Inquiry;

record InquiryRequest(
        @Schema(description = "FUNDING: 펀딩 열기·참여, TRANSFER: 송금 및 입금 확인, "
                + "ACCOUNT: 계정 및 로그인, SERVICE_ERROR: 서비스 오류, OTHER: 기타")
        @NotNull Inquiry.Category category,
        @NotBlank String title,
        @NotBlank @Size(max = Policy.INQUIRY_MAX_LENGTH) String content) {
}
