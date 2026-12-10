package kr.moadream.common.paging;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 목록 API의 페이지 요청(query `page`, `size`). `*Api` 메서드에 `@Valid @ParameterObject PageQuery query`로 받는다.
 * 비었으면 기본값, 범위를 벗어나거나 숫자가 아니면 400 ProblemDetail(`BAD_REQUEST`)이다.
 */
public record PageQuery(
        @Parameter(description = "0부터 시작하는 페이지 번호", schema = @Schema(defaultValue = "0", minimum = "0"))
        @Min(0) Integer page,
        @Parameter(description = "한 페이지 항목 수", schema = @Schema(defaultValue = "20", minimum = "1", maximum = "100"))
        @Min(1) @Max(MAX_SIZE) Integer size) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public PageQuery {
        page = page == null ? 0 : page;
        size = size == null ? DEFAULT_SIZE : size;
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("page 는 0 이상, size 는 1~" + MAX_SIZE + " 이어야 한다");
        }
    }

    /** SQL OFFSET. jOOQ: `.limit(query.size()).offset(query.offset())` */
    public long offset() {
        return (long) page * size;
    }
}
