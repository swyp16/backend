package kr.moadream.funding.domain;

/**
 * 받을 계좌로 고를 수 있는 금융기관.
 *
 * @param code 금융기관 코드 3자리. 예금주 조회 때 에이픽에 그대로 보낸다
 * @param name 화면에 보여 주는 이름(예: KB국민은행, 카카오뱅크)
 */
public record Bank(String code, String name) {
}
