package com.cosmocats.market.config.security;

import java.net.URI;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("market.security")
public record MarketSecurityProperties(
        Jwt jwt,
        List<String> reportingApiKeyHashes,
        NoAuth noAuth
) {

    public MarketSecurityProperties {
        reportingApiKeyHashes = reportingApiKeyHashes == null ? List.of() : reportingApiKeyHashes.stream()
                .filter(hash -> !hash.isBlank())
                .toList();
    }

    public record Jwt(URI jwkSetUri, String issuer) {
    }

    public record NoAuth(String subject, List<String> roles) {
    }
}
