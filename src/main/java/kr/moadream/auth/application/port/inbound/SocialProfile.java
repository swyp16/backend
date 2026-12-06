package kr.moadream.auth.application.port.inbound;

public record SocialProfile(String provider, String providerUserId, String email, String name) {
}
