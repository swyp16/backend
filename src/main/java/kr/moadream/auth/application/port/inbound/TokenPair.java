package kr.moadream.auth.application.port.inbound;

public record TokenPair(String accessToken, String refreshToken) {
}
