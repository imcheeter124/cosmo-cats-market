package com.cosmocats.market.featuretoggle;

import com.cosmocats.market.featuretoggle.aspect.FeatureToggleAspect;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

/**
 * Wraps an object in the same kind of proxy Spring creates, so the aspect can be unit tested without a context.
 */
public final class FeatureToggleProxy {

    private FeatureToggleProxy() {
    }

    public static <T> T wrap(T target, FeatureToggleService featureToggleService) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.setProxyTargetClass(true);
        factory.addAspect(new FeatureToggleAspect(featureToggleService));
        return factory.getProxy();
    }
}
