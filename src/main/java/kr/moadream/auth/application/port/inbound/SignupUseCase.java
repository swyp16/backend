package kr.moadream.auth.application.port.inbound;

public interface SignupUseCase {

    /** 약관 동의를 받은 뒤에 부른다. 회원을 만들고 로그인시킨다. */
    TokenPair signup(SocialProfile profile, String name);
}
