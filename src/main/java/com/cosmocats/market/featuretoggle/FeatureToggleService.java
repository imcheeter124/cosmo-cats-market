package com.cosmocats.market.featuretoggle;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

/**
 * Answers whether a feature is on. The flags are read from the configuration once at startup
 * (see {@code FeatureToggleConfiguration}) and kept in a thread-safe map.
 */
@Slf4j
public class FeatureToggleService {

    private final Map<String, Boolean> toggles = new ConcurrentHashMap<>();

    public FeatureToggleService(Map<String, Boolean> configuredToggles) {
        configuredToggles.forEach((featureName, enabled) -> toggles.put(key(featureName), enabled));
        log.info("Feature toggles: {}", new TreeMap<>(toggles));
    }

    public boolean isEnabled(FeatureToggles feature) {
        // A flag that is not configured counts as off, so an unfinished feature can't turn on by accident
        return toggles.getOrDefault(key(feature.getFeatureName()), false);
    }

    /**
     * Switches a feature at runtime without restarting the application. Used by tests.
     */
    public void setEnabled(FeatureToggles feature, boolean enabled) {
        toggles.put(key(feature.getFeatureName()), enabled);
    }

    // Property names are case-insensitive in Spring: an environment variable FEATURE_KITTYPRODUCTS_ENABLED
    // arrives as "kittyproducts", while application.properties says "kittyProducts"
    private static String key(String featureName) {
        return featureName.toLowerCase(Locale.ROOT);
    }
}
