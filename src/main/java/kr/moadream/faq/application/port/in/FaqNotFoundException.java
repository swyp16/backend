package kr.moadream.faq.application.port.in;

public class FaqNotFoundException extends RuntimeException {

    public FaqNotFoundException() {
        super("FAQ를 찾을 수 없습니다.");
    }
}
