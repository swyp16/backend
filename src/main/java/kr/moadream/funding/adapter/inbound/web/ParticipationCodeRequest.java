package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ParticipationCodeRequest(
        @Schema(description = "참여코드. 영문·숫자이고 대소문자를 가리지 않는다", example = "MOA001")
        @NotNull String code,
        @Schema(description = "공유 링크에서 왔으면 그 링크의 펀딩 ID. 아니면 보내지 않는다", example = "Mock0Fund002",
                nullable = true)
        String fundingId) {

    /** 참여코드는 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "ParticipationCodeRequest[code=***, fundingId=" + fundingId + "]";
    }
}
