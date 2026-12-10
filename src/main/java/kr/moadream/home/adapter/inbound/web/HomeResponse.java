package kr.moadream.home.adapter.inbound.web;

import java.util.List;

/**
 * 홈 요약.
 *
 * @param fundings 진행 중인 펀딩 최대 2개(내가 연 펀딩과 참여한 펀딩)
 * @param wishItems 내 위시리스트 최대 3개. 최근에 담은 상품부터
 */
public record HomeResponse(List<HomeFundingResponse> fundings, List<HomeWishItemResponse> wishItems) {
}
