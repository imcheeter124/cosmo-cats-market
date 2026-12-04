package com.cosmocats.market.service;

import static com.cosmocats.market.featuretoggle.FeatureToggles.COSMO_CATS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.market.domain.CosmoCat;
import com.cosmocats.market.featuretoggle.FeatureToggleProxy;
import com.cosmocats.market.featuretoggle.FeatureToggleService;
import com.cosmocats.market.featuretoggle.exception.FeatureNotAvailableException;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CosmoCatService behind the cosmoCats toggle")
class CosmoCatServiceTest {

    private final FeatureToggleService featureToggleService = new FeatureToggleService(Map.of());
    private final CosmoCatService cosmoCatService =
            FeatureToggleProxy.wrap(new CosmoCatService(), featureToggleService);

    @Test
    void shouldReturnCosmoCatsWhenFeatureIsOn() {
        featureToggleService.setEnabled(COSMO_CATS, true);

        assertThat(cosmoCatService.getCosmoCats())
                .extracting(CosmoCat::getName)
                .containsExactly("Luna", "Orion", "Nebula");
    }

    @Test
    void shouldThrowWhenFeatureIsOff() {
        featureToggleService.setEnabled(COSMO_CATS, false);

        assertThatThrownBy(cosmoCatService::getCosmoCats)
                .isInstanceOf(FeatureNotAvailableException.class)
                .hasMessage("Feature 'cosmoCats' is not available");
    }
}
