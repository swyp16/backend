package kr.moadream.funding.domain;

/** 참여코드(A04)를 맞혔을 때 열 화면. */
public enum CodeEntryResult {
    /** 진행 중. 펀딩 상세(E01). */
    DETAIL,
    /** 확인 대기 합계로 참여가 마감됐다(E01-A2). 종료가 아니다. */
    PARTICIPATION_CLOSED,
    /** 목표 달성·실패·취소. 마감 안내(S-2). */
    CLOSED;

    public static CodeEntryResult of(FundingStatus status) {
        return switch (status) {
            case IN_PROGRESS -> DETAIL;
            case PARTICIPATION_CLOSED -> PARTICIPATION_CLOSED;
            case ACHIEVED, FAILED, CANCELED -> CLOSED;
        };
    }
}
