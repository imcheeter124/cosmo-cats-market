package com.cosmocats.market.support;

import com.cosmocats.market.config.security.ApiKeyHasher;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Signs real JWTs for tests. The key pair exists only in memory while the tests run; its public part is
 * served by WireMock as the issuer's JWKS, exactly like the real issuer would do.
 */
public final class TestTokens {

    public static final String ISSUER = "https://auth.cosmo-cats.market";
    public static final String REPORTING_API_KEY = "test-reporting-key-" + UUID.randomUUID();

    private static final RSAKey SIGNING_KEY = generateKey();
    private static final RSAKey UNKNOWN_KEY = generateKey();

    private TestTokens() {
    }

    public static String jwks() {
        return new JWKSet(SIGNING_KEY.toPublicJWK()).toString();
    }

    public static String reportingApiKeyHash() {
        return ApiKeyHasher.sha256Hex(REPORTING_API_KEY);
    }

    public static String token(String subject, String... roles) {
        return sign(SIGNING_KEY, claims(subject, ISSUER, Instant.now().plus(Duration.ofMinutes(5)), roles));
    }

    public static String expiredToken(String subject, String... roles) {
        return sign(SIGNING_KEY, claims(subject, ISSUER, Instant.now().minus(Duration.ofMinutes(5)), roles));
    }

    public static String tokenFromOtherIssuer(String subject, String... roles) {
        return sign(SIGNING_KEY, claims(subject, "https://evil.example", Instant.now().plus(Duration.ofMinutes(5)), roles));
    }

    public static String tokenSignedWithUnknownKey(String subject, String... roles) {
        return sign(UNKNOWN_KEY, claims(subject, ISSUER, Instant.now().plus(Duration.ofMinutes(5)), roles));
    }

    static JWTClaimsSet claims(String subject, String issuer, Instant expiresAt, String... roles) {
        return new JWTClaimsSet.Builder()
                .subject(subject)
                .issuer(issuer)
                .issueTime(Date.from(Instant.now().minus(Duration.ofMinutes(10))))
                .expirationTime(Date.from(expiresAt))
                .claim("roles", List.of(roles))
                .build();
    }

    static String sign(RSAKey key, JWTClaimsSet claims) {
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not sign test token", e);
        }
    }

    static RSAKey generateKey() {
        try {
            return new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not generate RSA key", e);
        }
    }
}
