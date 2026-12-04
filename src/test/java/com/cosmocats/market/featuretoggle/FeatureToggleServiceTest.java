package com.cosmocats.market.featuretoggle;

import static com.cosmocats.market.featuretoggle.FeatureToggles.COSMO_CATS;
import static com.cosmocats.market.featuretoggle.FeatureToggles.KITTY_PRODUCTS;
import static org.assertj.core.api.Assertions.assertThat;

import com.cosmocats.market.config.FeatureToggleConfiguration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;

@ExtendWith(OutputCaptureExtension.class)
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

    @ParameterizedTest
    @ValueSource(strings = {"feature.kitty-products.enabled", "feature.kitty_products.enabled", "feature.KITTYPRODUCTS.enabled"})
    void shouldAcceptOtherSpellingsOfFlagName(String property) {
        FeatureToggleService service = configuration.featureToggleService(
                new MockEnvironment().withProperty(property, "true"));

        assertThat(service.isEnabled(KITTY_PRODUCTS)).isTrue();
    }

    @Test
    void shouldWarnAboutMisspelledFlagAtStartup(CapturedOutput output) {
        FeatureToggleService service = configuration.featureToggleService(
                new MockEnvironment().withProperty("feature.cosmoCat.enabled", "true"));

        assertThat(service.isEnabled(COSMO_CATS)).isFalse();
        assertThat(output).contains("Unknown feature flag 'cosmocat' in configuration");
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
