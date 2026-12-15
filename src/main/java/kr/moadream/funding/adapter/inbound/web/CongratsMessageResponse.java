package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

public record CongratsMessageResponse(
        @Schema(description = "메시지 ID. 읽음 저장에 쓴다", example = "Mock0Msg0001")
        String id,
        @Schema(description = "작성자 이름. 탈퇴한 작성자는 '탈퇴한 사용자'다", example = "박지훈")
        String authorName,
        @Schema(description = "메시지 내용", example = "생일 축하해! 갖고 싶던 거 꼭 받길 바라")
        String content,
        @Schema(description = "카드 테마 코드. 작성자가 고른 값 그대로다. 테마 목록은 참여 기능에서 정해진다", example = "THEME_1")
        String cardTheme,
        @Schema(description = "작성 일시(UTC)", example = "2026-12-03T05:20:00Z")
        Instant createdAt,
        @Schema(description = "읽음 여부. 카드를 닫으면 true 로 저장된다. 로그인하지 않았으면 항상 false 다", example = "false")
        boolean read) {
}
