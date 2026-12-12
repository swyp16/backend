package kr.moadream.funding.domain;

/** 공유 링크(/f/{fundingId})로 들어왔을 때 열 화면. */
public enum LinkEntryResult {
    /** 진행 중. 펀딩 상세(E01). */
    DETAIL,
    /** 확인 대기 합계로 참여가 마감됐다(E01-A2). 종료가 아니다. */
    PARTICIPATION_CLOSED,
    /** 목표 달성·실패·취소. 종료 상세이고 계좌 정보는 보이지 않는다. */
    ENDED_DETAIL,
    /** 친구 몰래 펀딩인데 볼 권한이 없다. 참여코드 입력(A04)으로 간다. 없는 펀딩도 같다. */
    CODE_REQUIRED;

    public static LinkEntryResult of(FundingStatus status) {
        return switch (status) {
            case IN_PROGRESS -> DETAIL;
            case PARTICIPATION_CLOSED -> PARTICIPATION_CLOSED;
            case ACHIEVED, FAILED, CANCELED -> ENDED_DETAIL;
        };
    }
}
