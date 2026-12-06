package kr.moadream.auth.adapter.outbound.jwt;

import java.time.Instant;
import kr.moadream.auth.application.port.outbound.AccessTokenPort;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
class JwtAccessTokenAdapter implements AccessTokenPort {

    private final JwtEncoder encoder;

    JwtAccessTokenAdapter(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String issue(String memberId, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(memberId)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
