package com.cosmocats.market.support;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

/**
 * Local helper behind {@code ./gradlew devToken}: keeps a private signing key in .dev-keys/ (ignored by git),
 * writes the matching public JWKS for the WireMock issuer from compose.yaml and prints a token valid for one hour.
 */
public final class DevTokenTool {

    private static final Path PRIVATE_KEY = Path.of(".dev-keys", "jwt-signing-key.json");
    private static final Path JWKS = Path.of("scripts", "docker", "jwt-issuer-mock", "__files", "jwks.json");

    private DevTokenTool() {
    }

    public static void main(String[] args) throws Exception {
        String subject = args.length > 0 ? args[0] : "local-cat";
        String[] roles = (args.length > 1 ? args[1] : "CUSTOMER").split(",");

        RSAKey key = loadOrCreateKey();
        Files.createDirectories(JWKS.getParent());
        Files.writeString(JWKS, new JWKSet(key.toPublicJWK()).toString());

        String token = TestTokens.sign(key,
                TestTokens.claims(subject, TestTokens.ISSUER, Instant.now().plus(Duration.ofHours(1)), roles));
        System.out.println("JWKS written to " + JWKS + " (restart the jwt-issuer container if the key is new)");
        System.out.println("Token for '" + subject + "' with roles " + String.join(",", roles) + ", valid for 1 hour:");
        System.out.println(token);
    }

    private static RSAKey loadOrCreateKey() throws Exception {
        if (Files.exists(PRIVATE_KEY)) {
            return RSAKey.parse(Files.readString(PRIVATE_KEY));
        }
        RSAKey key = TestTokens.generateKey();
        Files.createDirectories(PRIVATE_KEY.getParent());
        Files.writeString(PRIVATE_KEY, key.toJSONString());
        System.out.println("New signing key created in " + PRIVATE_KEY + " - never commit it");
        return key;
    }
}
