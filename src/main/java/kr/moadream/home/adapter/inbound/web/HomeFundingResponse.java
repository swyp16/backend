package kr.moadream.home.adapter.inbound.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/**
 * 홈의 진행 중인 펀딩 카드.
 *
 * @param role 내가 연 펀딩인지 참여한 펀딩인지
 * @param title 펀딩 이름
 * @param goalAmount 목표 금액(원)
 * @param confirmedAmount 확인 완료 합계(원). 모인 금액과 달성률의 기준이다
 * @param pendingAmount 확인 대기 합계(원)
 * @param endDate 마감일(KST). 이날이 끝나면 마감이다
 * @param imageUrl 대표 상품 사진 주소. 없으면 null
 */
public record HomeFundingResponse(
        String id,
        Role role,
        String title,
        long goalAmount,
        @Schema(description = "확인 완료 합계(원). 모인 금액과 달성률의 기준") long confirmedAmount,
        @Schema(description = "확인 대기 합계(원)") long pendingAmount,
        @Schema(description = "마감일(KST). 이날이 끝나면 마감", example = "2026-12-14") LocalDate endDate,
        @Schema(description = "대표 상품 사진 주소. 없으면 null", nullable = true) String imageUrl) {

    @Schema(description = "OPENER: 내가 연 펀딩, PARTICIPANT: 참여한 펀딩")
    public enum Role {
        OPENER,
        PARTICIPANT
    }
}
