package com.cosmocats.market.featuretoggle;

import static com.cosmocats.market.featuretoggle.FeatureToggles.COSMO_CATS;
import static com.cosmocats.market.featuretoggle.FeatureToggles.KITTY_PRODUCTS;
import static org.assertj.core.api.Assertions.assertThat;

import com.cosmocats.market.config.FeatureToggleConfiguration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;

@DisplayName("Feature toggles from configuration")
class FeatureToggleServiceTest {

    private final FeatureToggleConfiguration configuration = new FeatureToggleConfiguration();

    @Test
    void shouldReadFlagsFromProperties() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("feature.cosmoCats.enabled", "true")
                .withProperty("feature.kittyProducts.enabled", "false");

        FeatureToggleService service = configuration.featureToggleService(environment);

        assertThat(service.isEnabled(COSMO_CATS)).isTrue();
        assertThat(service.isEnabled(KITTY_PRODUCTS)).isFalse();
    }

    @Test
    void shouldLetEnvironmentVariableOverrideProperties() {
        MockEnvironment environment = new MockEnvironment().withProperty("feature.kittyProducts.enabled", "false");
        environment.getPropertySources().addFirst(new SystemEnvironmentPropertySource(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                Map.of("FEATURE_KITTYPRODUCTS_ENABLED", "true")));

        FeatureToggleService service = configuration.featureToggleService(environment);

        assertThat(service.isEnabled(KITTY_PRODUCTS)).isTrue();
    }

    @Test
    void shouldEnableFeatureFromEnvironmentVariableAlone() {
        // The variable arrives as "kittyproducts", the enum says "kittyProducts"
        MockEnvironment environment = new MockEnvironment();
        environment.getPropertySources().addFirst(new SystemEnvironmentPropertySource(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                Map.of("FEATURE_KITTYPRODUCTS_ENABLED", "true")));

        FeatureToggleService service = configuration.featureToggleService(environment);

        assertThat(service.isEnabled(KITTY_PRODUCTS)).isTrue();
    }

    @Test
    void shouldTreatMissingFlagAsOff() {
        FeatureToggleService service = configuration.featureToggleService(new MockEnvironment());

        assertThat(service.isEnabled(COSMO_CATS)).isFalse();
        assertThat(service.isEnabled(KITTY_PRODUCTS)).isFalse();
    }

    @Test
    void shouldSwitchFlagAtRuntime() {
        FeatureToggleService service = new FeatureToggleService(Map.of("cosmoCats", true));

        service.setEnabled(COSMO_CATS, false);

        assertThat(service.isEnabled(COSMO_CATS)).isFalse();
    }
}
