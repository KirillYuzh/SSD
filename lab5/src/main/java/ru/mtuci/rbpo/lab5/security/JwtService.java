package ru.mtuci.rbpo.lab5.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;
import org.springframework.stereotype.Service;
import ru.mtuci.rbpo.lab5.exception.UnauthorizedException;

/**
 * Создаёт и проверяет access- и refresh-токены. Оба подписаны HS256, различаются
 * claim type и временем жизни; каждый выпуск получает собственный jti.
 */
@Service
public class JwtService {

    private static final String CLAIM_TYPE = "type";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final byte[] secret;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public JwtService(JwtProperties properties) {
        if (
            properties.secret() == null ||
            properties.secret().getBytes(StandardCharsets.UTF_8).length < 32
        ) {
            throw new IllegalStateException(
                "Секрет JWT должен содержать не менее 32 байт"
            );
        }
        if (properties.accessTtl() == null || properties.refreshTtl() == null) {
            throw new IllegalStateException(
                "Не заданы сроки действия access- и refresh-токенов"
            );
        }
        this.secret = properties.secret().getBytes(StandardCharsets.UTF_8);
        this.accessTtl = properties.accessTtl();
        this.refreshTtl = properties.refreshTtl();
    }

    public IssuedToken createAccessToken(String username) {
        return createToken(username, TYPE_ACCESS, accessTtl);
    }

    public IssuedToken createRefreshToken(String username) {
        return createToken(username, TYPE_REFRESH, refreshTtl);
    }

    public TokenClaims validateAccessToken(String token) {
        return validateToken(token, TYPE_ACCESS, "Недействительный access-токен");
    }

    public TokenClaims validateRefreshToken(String token) {
        return validateToken(
            token,
            TYPE_REFRESH,
            "Недействительный refresh-токен"
        );
    }

    private IssuedToken createToken(
        String username,
        String type,
        Duration ttl
    ) {
        Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(ttl);
        String jti = UUID.randomUUID().toString();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .subject(username)
            .claim(CLAIM_TYPE, type)
            .jwtID(jti)
            .issueTime(Date.from(issuedAt))
            .expirationTime(Date.from(expiresAt))
            .build();
        try {
            SignedJWT jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims
            );
            jwt.sign(new MACSigner(secret));
            return new IssuedToken(jwt.serialize(), jti, expiresAt);
        } catch (Exception exception) {
            throw new IllegalStateException(
                "Не удалось подписать JWT",
                exception
            );
        }
    }

    private TokenClaims validateToken(
        String token,
        String expectedType,
        String errorMessage
    ) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException(errorMessage);
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (
                !JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) ||
                !jwt.verify(new MACVerifier(secret))
            ) {
                throw new UnauthorizedException(errorMessage);
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            String subject = claims.getSubject();
            String type = claims.getStringClaim(CLAIM_TYPE);
            String jti = claims.getJWTID();
            Date issuedAt = claims.getIssueTime();
            Date expiresAt = claims.getExpirationTime();
            if (
                subject == null ||
                subject.isBlank() ||
                jti == null ||
                jti.isBlank() ||
                issuedAt == null ||
                expiresAt == null ||
                !expectedType.equals(type)
            ) {
                throw new UnauthorizedException(errorMessage);
            }
            Instant expiry = expiresAt.toInstant();
            if (!expiry.isAfter(Instant.now())) {
                throw new UnauthorizedException(errorMessage);
            }
            return new TokenClaims(subject, jti, expiry);
        } catch (UnauthorizedException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new UnauthorizedException(errorMessage);
        }
    }

    public record IssuedToken(String value, String jti, Instant expiresAt) {}

    public record TokenClaims(String username, String jti, Instant expiresAt) {}
}
