package kr.moadream.auth.application.port.in;

public record SocialProfile(String provider, String providerUserId, String email, String name) {
}
