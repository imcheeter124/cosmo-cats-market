package com.cosmocats.market.featuretoggle.annotation;

import com.cosmocats.market.featuretoggle.FeatureToggles;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The method (or every method of the class) runs only while the feature is on.
 * When it is off, {@code FeatureNotAvailableException} is thrown instead.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface FeatureToggle {

    FeatureToggles value();
}
