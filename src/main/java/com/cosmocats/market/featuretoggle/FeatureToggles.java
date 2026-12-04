package com.cosmocats.market.featuretoggle;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Every feature that can be switched on or off. The name is the key in the configuration:
 * {@code feature.<featureName>.enabled}.
 */
@Getter
@RequiredArgsConstructor
public enum FeatureToggles {

    COSMO_CATS("cosmoCats"),
    KITTY_PRODUCTS("kittyProducts");

    private final String featureName;
}
