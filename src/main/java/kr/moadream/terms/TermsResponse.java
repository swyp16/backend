package kr.moadream.terms;

/**
 * 약관 문서 하나의 응답. 화면에는 제목과 원문 텍스트만 보여준다.
 *
 * @param type    약관 종류 (예: TERMS_OF_SERVICE)
 * @param title   약관 제목
 * @param content 약관 원문 텍스트 (줄바꿈 유지)
 */
public record TermsResponse(String type, String title, String content) {
}
