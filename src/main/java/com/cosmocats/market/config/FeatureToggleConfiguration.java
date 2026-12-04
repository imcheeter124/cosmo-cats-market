package com.cosmocats.market.config;

import com.cosmocats.market.featuretoggle.FeatureToggleService;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class FeatureToggleConfiguration {

    private static final String PREFIX = "feature";

    /**
     * Collects every {@code feature.<name>.enabled} flag into one map, so a new flag needs no new properties class.
     * The values come from the environment: application.properties, a profile file or an environment variable
     * such as {@code FEATURE_KITTYPRODUCTS_ENABLED=true}.
     */
    @Bean
    public FeatureToggleService featureToggleService(Environment environment) {
        Map<String, Boolean> toggles = new HashMap<>();
        Binder.get(environment)
                .bind(PREFIX, Bindable.mapOf(String.class, FeatureFlag.class))
                .orElseGet(Map::of)
                .forEach((featureName, flag) -> toggles.put(featureName, flag.enabled()));
        return new FeatureToggleService(toggles);
    }

    public record FeatureFlag(boolean enabled) {
    }
}
