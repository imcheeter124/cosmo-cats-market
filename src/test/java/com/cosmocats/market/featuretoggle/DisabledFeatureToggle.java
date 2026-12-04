package com.cosmocats.market.featuretoggle;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Turns the feature off for one test; the previous value comes back after the test.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@ExtendWith(FeatureToggleExtension.class)
public @interface DisabledFeatureToggle {

    FeatureToggles value();
}
