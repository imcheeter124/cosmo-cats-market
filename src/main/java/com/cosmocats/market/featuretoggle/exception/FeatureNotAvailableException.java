package com.cosmocats.market.featuretoggle.exception;

import com.cosmocats.market.featuretoggle.FeatureToggles;

public class FeatureNotAvailableException extends RuntimeException {

    public FeatureNotAvailableException(FeatureToggles feature) {
        super("Feature '" + feature.getFeatureName() + "' is not available");
    }
}
