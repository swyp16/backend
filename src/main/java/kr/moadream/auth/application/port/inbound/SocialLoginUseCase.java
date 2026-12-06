package kr.moadream.auth.application.port.inbound;

import java.util.Optional;

public interface SocialLoginUseCase {

    /** 가입한 계정이면 로그인시키고, 처음이면 비어 있다. */
    Optional<TokenPair> login(SocialProfile profile);
}
