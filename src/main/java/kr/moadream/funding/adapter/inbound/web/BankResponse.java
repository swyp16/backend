package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;

public record BankResponse(
        @Schema(description = "금융기관 코드 3자리. 예금주 조회의 bankCode 로 보낸다", example = "004")
        String code,
        @Schema(description = "화면에 보여 주는 이름", example = "KB국민은행")
        String name) {
}
