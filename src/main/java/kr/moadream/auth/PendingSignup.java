package kr.moadream.auth;

import java.util.Locale;
import java.util.Map;
import kr.moadream.member.MemberService;
import kr.moadream.member.SocialProvider;

record PendingSignup(SocialProvider provider, String providerUserId, String email, String name) {

    static PendingSignup from(String registrationId, Map<String, Object> attributes) {
        SocialProvider provider = SocialProvider.valueOf(registrationId.toUpperCase(Locale.ROOT));
        return switch (provider) {
            case GOOGLE -> of(provider, attributes.get("sub"), attributes.get("email"), attributes.get("name"));
            case KAKAO -> {
                Map<?, ?> account = map(attributes.get("kakao_account"));
                Map<?, ?> profile = map(account.get("profile"));
                yield of(provider, attributes.get("id"), account.get("email"), profile.get("nickname"));
            }
            case NAVER -> {
                Map<?, ?> response = map(attributes.get("response"));
                yield of(provider, response.get("id"), response.get("email"), response.get("name"));
            }
        };
    }

    private static PendingSignup of(SocialProvider provider, Object id, Object email, Object name) {
        if (id == null || id.toString().isBlank()) {
            throw new IllegalArgumentException("계정 ID가 없다: " + provider);
        }
        String trimmed = name == null ? "" : name.toString().strip();
        if (trimmed.length() > MemberService.NAME_MAX_LENGTH) {
            trimmed = trimmed.substring(0, MemberService.NAME_MAX_LENGTH);
        }
        return new PendingSignup(provider, String.valueOf(id), email == null ? null : email.toString(), trimmed);
    }

    private static Map<?, ?> map(Object value) {
        return value instanceof Map<?, ?> m ? m : Map.of();
    }
}
