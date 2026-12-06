package kr.moadream.auth.adapter.inbound.web;

import java.util.Locale;
import java.util.Map;
import kr.moadream.auth.application.port.inbound.SocialProfile;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;

final class SocialAttributes {

    private SocialAttributes() {
    }

    static SocialProfile parse(String registrationId, Map<String, Object> attributes) {
        String provider = registrationId.toUpperCase(Locale.ROOT);
        return switch (provider) {
            case "GOOGLE" -> of(provider, attributes.get("sub"), attributes.get("email"), attributes.get("name"));
            case "KAKAO" -> {
                Map<?, ?> account = map(attributes.get("kakao_account"));
                Map<?, ?> profile = map(account.get("profile"));
                yield of(provider, attributes.get("id"), account.get("email"), profile.get("nickname"));
            }
            case "NAVER" -> {
                Map<?, ?> response = map(attributes.get("response"));
                yield of(provider, response.get("id"), response.get("email"), response.get("name"));
            }
            default -> throw new IllegalArgumentException("모르는 제공자: " + registrationId);
        };
    }

    private static SocialProfile of(String provider, Object id, Object email, Object name) {
        if (id == null || id.toString().isBlank()) {
            throw new IllegalArgumentException("계정 ID가 없다: " + provider);
        }
        String trimmed = name == null ? "" : name.toString().strip();
        if (trimmed.length() > JoinMemberUseCase.NAME_MAX_LENGTH) {
            trimmed = trimmed.substring(0, JoinMemberUseCase.NAME_MAX_LENGTH);
        }
        return new SocialProfile(provider, String.valueOf(id), email == null ? null : email.toString(), trimmed);
    }

    private static Map<?, ?> map(Object value) {
        return value instanceof Map<?, ?> m ? m : Map.of();
    }
}
