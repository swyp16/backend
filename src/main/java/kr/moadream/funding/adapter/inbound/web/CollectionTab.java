package kr.moadream.funding.adapter.inbound.web;

/** 모금 현황(D01) 목록 탭. */
public enum CollectionTab {
    /** 확인 대기 건만. 기본 탭이다. */
    PENDING,
    /** 확인 완료 건만. 끝난 펀딩에서는 돌려줄 사람 목록(D01-F)이다. */
    CONFIRMED,
    /** 전체. 메시지만 남긴 건도 들어간다. */
    ALL
}
