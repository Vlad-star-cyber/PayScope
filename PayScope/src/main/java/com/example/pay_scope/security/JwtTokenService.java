package com.example.pay_scope.security;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Выдача токена доступа при входе (UC-01). */
@Service
@RequiredArgsConstructor
public class JwtTokenService implements TokenService {

    private static final String ISSUER = "pay-scope";

    private final JwtEncoder encoder;
    private final Clock clock;

    @Value("${app.security.jwt-ttl-minutes:120}")
    private long ttlMinutes;

    @Override
    public String issue(AuthUser user) {
        Instant now = clock.instant();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(ttlMinutes)))
                .subject(user.id().toHexString())
                .claim(JwtAuthUserConverter.CLAIM_LOGIN, user.login())
                .claim(JwtAuthUserConverter.CLAIM_ROLE, user.role().name());
        if (user.clientId() != null) {
            claims.claim(JwtAuthUserConverter.CLAIM_CLIENT_ID, user.clientId().toHexString());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}