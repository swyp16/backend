package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record CongratsSummaryResponse(
        @Schema(description = "메시지 수. 삭제한 메시지는 세지 않는다. 0이면 빈 화면(F04-E)이다", example = "3")
        int messageCount,
        @Schema(description = "아바타용 작성자 이름. 메시지 작성 시각 내림차순, 같은 사람은 한 번만 준다. "
                + "탈퇴한 작성자는 '탈퇴한 사용자'다. 메시지가 없으면 빈 배열이다")
        List<String> authorNames) {
}
