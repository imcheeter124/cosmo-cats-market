package com.cosmocats.market.featuretoggle.aspect;

import com.cosmocats.market.featuretoggle.FeatureToggleService;
import com.cosmocats.market.featuretoggle.FeatureToggles;
import com.cosmocats.market.featuretoggle.annotation.FeatureToggle;
import com.cosmocats.market.featuretoggle.exception.FeatureNotAvailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Checks the feature flag before a method marked with {@link FeatureToggle} runs.
 * Spring wraps such beans in a proxy, so the check happens only for calls that come from outside the bean:
 * a call to another method of the same class ({@code this.method()}) skips the proxy and is not checked.
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FeatureToggleAspect {

    private final FeatureToggleService featureToggleService;

    @Around("@annotation(featureToggle)")
    public Object checkMethodToggle(ProceedingJoinPoint joinPoint, FeatureToggle featureToggle) throws Throwable {
        return proceedIfEnabled(joinPoint, featureToggle.value());
    }

    // A toggle on the class covers all its methods, a method with its own toggle follows its own flag
    @Around("@within(featureToggle) && !@annotation(com.cosmocats.market.featuretoggle.annotation.FeatureToggle)")
    public Object checkClassToggle(ProceedingJoinPoint joinPoint, FeatureToggle featureToggle) throws Throwable {
        return proceedIfEnabled(joinPoint, featureToggle.value());
    }

    private Object proceedIfEnabled(ProceedingJoinPoint joinPoint, FeatureToggles feature) throws Throwable {
        if (!featureToggleService.isEnabled(feature)) {
            // info, not debug: in production this line tells a "feature is off" 404 apart from a wrong URL
            log.info("Call to {} blocked: feature '{}' is off",
                    joinPoint.getSignature().toShortString(), feature.getFeatureName());
            throw new FeatureNotAvailableException(feature);
        }
        return joinPoint.proceed();
    }
}
