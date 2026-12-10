package kr.moadream.terms.domain;

public enum TermsType {

    TERMS_OF_SERVICE("이용약관", true),
    PRIVACY_CONSENT("개인정보 수집·이용 동의", true),
    PRIVACY_POLICY("개인정보처리방침", false);

    private final String title;
    private final boolean consentRequired;

    TermsType(String title, boolean consentRequired) {
        this.title = title;
        this.consentRequired = consentRequired;
    }

    public String title() {
        return title;
    }

    /** 가입할 때 동의를 받는 약관인지. 개인정보처리방침은 공개 문서라 동의받지 않는다. */
    public boolean consentRequired() {
        return consentRequired;
    }
}
