package kr.moadream.terms;

/**
 * 서비스 안에서 보여주는 약관 종류. DB에 저장하지 않고 본문 파일 위치와 제목만 가진다.
 */
enum TermsType {

    TERMS_OF_SERVICE("이용약관", "terms/terms-of-service.md"),
    PRIVACY_CONSENT("개인정보 수집·이용 동의", "terms/privacy-consent.md"),
    PRIVACY_POLICY("개인정보처리방침", "terms/privacy-policy.md");

    private final String title;
    private final String resourcePath;

    TermsType(String title, String resourcePath) {
        this.title = title;
        this.resourcePath = resourcePath;
    }

    String title() {
        return title;
    }

    String resourcePath() {
        return resourcePath;
    }
}
