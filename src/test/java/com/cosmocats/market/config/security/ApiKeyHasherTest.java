package com.cosmocats.market.config.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("API key hashing")
class ApiKeyHasherTest {

    @Test
    void shouldProduceStandardSha256() {
        // Known test vector from FIPS 180-2
        assertThat(ApiKeyHasher.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void shouldMatchOnlyTheRightKey() {
        String hash = ApiKeyHasher.sha256Hex("secret-key");

        assertThat(ApiKeyHasher.matches("secret-key", hash)).isTrue();
        assertThat(ApiKeyHasher.matches("secret-key", hash.toUpperCase())).isTrue();
        assertThat(ApiKeyHasher.matches("secret-kez", hash)).isFalse();
        assertThat(ApiKeyHasher.matches("", hash)).isFalse();
    }

    @Test
    void shouldIgnoreBlankHashesAndMissingList() {
        MarketSecurityProperties withBlanks = new MarketSecurityProperties(null, Arrays.asList("abc", " ", ""), null);
        MarketSecurityProperties withoutList = new MarketSecurityProperties(null, null, null);

        assertThat(withBlanks.reportingApiKeyHashes()).containsExactly("abc");
        assertThat(withoutList.reportingApiKeyHashes()).isEqualTo(List.of());
    }

    @Test
    void shouldFailClearlyWhenAlgorithmIsMissing() {
        assertThatThrownBy(() -> ApiKeyHasher.digestHex("SHA-999", "abc"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("SHA-999 is not available");
    }
}
