package kr.moadream.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.member.MemberService;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AuthService {

    static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    static final Duration REFRESH_TTL = Duration.ofDays(14);
    static final Duration REFRESH_REUSE_GRACE = Duration.ofSeconds(30);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final MemberService memberService;
    private final RefreshTokenRepository refreshTokens;
    private final JwtEncoder jwtEncoder;
    private final Clock clock;

    AuthService(MemberService memberService, RefreshTokenRepository refreshTokens, JwtEncoder jwtEncoder,
            Clock clock) {
        this.memberService = memberService;
        this.refreshTokens = refreshTokens;
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
    }

    TokenPair login(String memberId) {
        return issue(memberId, NanoId.generate());
    }

    private TokenPair issue(String memberId, String familyId) {
        Instant now = Instant.now(clock);
        List<RefreshToken> stale = new ArrayList<>(refreshTokens.findByMemberIdAndExpiresAtBefore(memberId, now));
        stale.addAll(refreshTokens.findByMemberIdAndRotatedAtBefore(memberId, now.minus(REFRESH_REUSE_GRACE)));
        refreshTokens.deleteAllInBatch(stale);

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(memberId, familyId, hash(refreshToken), now.plus(REFRESH_TTL)));
        return new TokenPair(accessToken(memberId, now), refreshToken);
    }

    TokenPair signup(PendingSignup pending, String name) {
        String memberId = memberService.join(pending.provider(), pending.providerUserId(), pending.email(), name);
        return login(memberId);
    }

    TokenPair refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw AuthException.loginRequired();
        }
        Instant now = Instant.now(clock);
        RefreshToken token = refreshTokens.findForUpdateByTokenHash(hash(refreshToken))
                .filter(found -> found.isUsableAt(now, REFRESH_REUSE_GRACE))
                .filter(found -> memberService.isActive(found.getMemberId()))
                .orElseThrow(AuthException::sessionExpired);
        token.rotate(now);
        return issue(token.getMemberId(), token.getFamilyId());
    }

    void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isEmpty()) {
            refreshTokens.findByTokenHash(hash(refreshToken)).ifPresent(token -> {
                refreshTokens.findForUpdateByFamilyId(token.getFamilyId());
                refreshTokens.deleteAllInBatch(refreshTokens.findByFamilyId(token.getFamilyId()));
            });
        }
    }

    private String accessToken(String memberId, Instant now) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(memberId)
                .issuedAt(now)
                .expiresAt(now.plus(ACCESS_TTL))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
