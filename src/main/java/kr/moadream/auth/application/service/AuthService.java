package kr.moadream.auth.application.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import kr.moadream.auth.application.port.inbound.AuthException;
import kr.moadream.auth.application.port.inbound.SessionUseCase;
import kr.moadream.auth.application.port.inbound.SignupUseCase;
import kr.moadream.auth.application.port.inbound.SocialLoginUseCase;
import kr.moadream.auth.application.port.inbound.SocialProfile;
import kr.moadream.auth.application.port.inbound.TokenPair;
import kr.moadream.auth.application.port.outbound.AccessTokenPort;
import kr.moadream.auth.application.port.outbound.RefreshTokenPort;
import kr.moadream.auth.domain.RefreshToken;
import kr.moadream.common.persistence.NanoId;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.LockMemberUseCase;
import kr.moadream.terms.application.port.inbound.AgreeTermsUseCase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AuthService implements SocialLoginUseCase, SignupUseCase, SessionUseCase {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JoinMemberUseCase joinMember;
    private final LockMemberUseCase lockMember;
    private final AgreeTermsUseCase agreeTerms;
    private final RefreshTokenPort refreshTokens;
    private final AccessTokenPort accessTokens;
    private final Clock clock;

    AuthService(JoinMemberUseCase joinMember, LockMemberUseCase lockMember, AgreeTermsUseCase agreeTerms,
            RefreshTokenPort refreshTokens, AccessTokenPort accessTokens, Clock clock) {
        this.joinMember = joinMember;
        this.lockMember = lockMember;
        this.agreeTerms = agreeTerms;
        this.refreshTokens = refreshTokens;
        this.accessTokens = accessTokens;
        this.clock = clock;
    }

    @Override
    public Optional<TokenPair> login(SocialProfile profile) {
        return joinMember.findMemberId(profile.provider(), profile.providerUserId()).map(this::startSession);
    }

    @Override
    public TokenPair signup(SocialProfile profile, String name) {
        // 다른 창에서 먼저 가입을 끝냈으면 그 회원으로 로그인시키고, 이번 제출의 동의는 남기지 않는다.
        Optional<String> joined = joinMember.findMemberId(profile.provider(), profile.providerUserId());
        if (joined.isPresent()) {
            return startSession(joined.get());
        }
        Instant agreedAt = Instant.now(clock);
        String memberId = joinMember.join(profile.provider(), profile.providerUserId(), profile.email(), name,
                agreedAt);
        agreeTerms.agreeRequired(memberId, agreedAt);
        return startSession(memberId);
    }

    @Override
    public TokenPair refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isEmpty()) {
            throw AuthException.loginRequired();
        }
        String tokenHash = hash(refreshToken);
        RefreshTokenPort.Owner owner = refreshTokens.findOwnerByHash(tokenHash)
                .orElseThrow(AuthException::sessionExpired);
        if (!lockMember.lockActive(owner.memberId())) {
            throw AuthException.sessionExpired();
        }
        Instant now = Instant.now(clock);
        RefreshToken token = refreshTokens.findByHash(tokenHash)
                .filter(found -> found.isUsableAt(now, REFRESH_REUSE_GRACE))
                .orElseThrow(AuthException::sessionExpired);
        token.rotate(now);
        refreshTokens.save(token);
        return issue(token.memberId(), token.familyId());
    }

    @Override
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isEmpty()) {
            refreshTokens.findOwnerByHash(hash(refreshToken)).ifPresent(owner -> {
                lockMember.lockActive(owner.memberId());
                refreshTokens.deleteFamily(owner.familyId());
            });
        }
    }

    private TokenPair startSession(String memberId) {
        return issue(memberId, NanoId.generate());
    }

    private TokenPair issue(String memberId, String familyId) {
        Instant now = Instant.now(clock);
        refreshTokens.deleteExpired(memberId, now);

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(RefreshToken.issue(memberId, familyId, hash(refreshToken), now.plus(REFRESH_TTL)));
        return new TokenPair(accessTokens.issue(memberId, now, now.plus(ACCESS_TTL)), refreshToken);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
