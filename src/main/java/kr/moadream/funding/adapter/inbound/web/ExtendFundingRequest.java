package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ExtendFundingRequest(
        @Schema(description = "화면에 보이는 지금 마감일(KST, yyyy-MM-dd). 저장된 마감일과 같아야 연장한다",
                example = "2026-12-20")
        @NotNull LocalDate endDate) {
}
