package kr.moadream.common.paging;

import java.util.List;

/** 목록 API의 공통 응답. 목록은 반드시 이 타입으로 내린다. */
public record PageResponse<T>(List<T> items, int page, int size, long totalCount, boolean hasNext) {

    /** items 는 query 로 자른 한 페이지, totalCount 는 같은 조건의 전체 건수다. */
    public static <T> PageResponse<T> of(List<T> items, PageQuery query, long totalCount) {
        if (items.size() > query.size()) {
            throw new IllegalArgumentException("items 가 size 보다 많다: " + items.size() + " > " + query.size());
        }
        return new PageResponse<>(List.copyOf(items), query.page(), query.size(), totalCount,
                query.offset() + items.size() < totalCount);
    }
}
