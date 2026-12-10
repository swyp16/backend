package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(enumAsRef = true, description = "펀딩 카드 상태. IN_PROGRESS: 진행 중, "
        + "ACHIEVED: 목표 달성(확인 대기 포함 목표에 닿아 참여 마감된 것도), FAILED: 목표를 채우지 못하고 마감, "
        + "CANCELED: 개설자가 취소. 마감일이 지난 펀딩은 IN_PROGRESS 가 아니다.")
public enum FundingCardStatus {
    IN_PROGRESS,
    ACHIEVED,
    FAILED,
    CANCELED
}
