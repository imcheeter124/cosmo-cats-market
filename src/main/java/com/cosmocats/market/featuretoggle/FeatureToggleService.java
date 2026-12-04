package com.cosmocats.market.featuretoggle;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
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
        warnAboutUnknownFlags();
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

    // A misspelled flag (feature.cosmoCat.enabled) would leave the feature off without any hint, so say it once
    private void warnAboutUnknownFlags() {
        Set<String> knownKeys = Arrays.stream(FeatureToggles.values())
                .map(feature -> key(feature.getFeatureName()))
                .collect(Collectors.toSet());
        toggles.keySet().stream()
                .filter(key -> !knownKeys.contains(key))
                .sorted()
                .forEach(key -> log.warn("Unknown feature flag '{}' in configuration, no feature uses it", key));
    }

    // Spring accepts several spellings of one property: cosmoCats, cosmo-cats, cosmo_cats in a file
    // and FEATURE_COSMOCATS_ENABLED (arrives as "cosmocats") in the environment. All of them are the same flag.
    private static String key(String featureName) {
        return featureName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
