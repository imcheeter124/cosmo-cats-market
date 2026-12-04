package com.cosmocats.market.featuretoggle;

import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Switches flags in the running application before a test marked with {@link EnabledFeatureToggle} or
 * {@link DisabledFeatureToggle} and restores them afterwards. All integration tests share one Spring context,
 * so a flag left switched would leak into the next test.
 */
class FeatureToggleExtension implements BeforeEachCallback, AfterEachCallback {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(FeatureToggleExtension.class);
    private static final String PREVIOUS_VALUES = "previousValues";

    @Override
    public void beforeEach(ExtensionContext context) {
        FeatureToggleService featureToggleService = featureToggleService(context);
        Map<FeatureToggles, Boolean> previousValues = new EnumMap<>(FeatureToggles.class);
        requestedValues(context.getRequiredTestMethod()).forEach((feature, enabled) -> {
            previousValues.put(feature, featureToggleService.isEnabled(feature));
            featureToggleService.setEnabled(feature, enabled);
        });
        context.getStore(NAMESPACE).put(PREVIOUS_VALUES, previousValues);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void afterEach(ExtensionContext context) {
        Map<FeatureToggles, Boolean> previousValues = context.getStore(NAMESPACE).remove(PREVIOUS_VALUES, Map.class);
        if (previousValues != null) {
            previousValues.forEach(featureToggleService(context)::setEnabled);
        }
    }

    private static Map<FeatureToggles, Boolean> requestedValues(Method testMethod) {
        Map<FeatureToggles, Boolean> values = new EnumMap<>(FeatureToggles.class);
        AnnotationSupport.findAnnotation(testMethod, EnabledFeatureToggle.class)
                .ifPresent(toggle -> values.put(toggle.value(), true));
        AnnotationSupport.findAnnotation(testMethod, DisabledFeatureToggle.class)
                .ifPresent(toggle -> values.put(toggle.value(), false));
        return values;
    }

    private static FeatureToggleService featureToggleService(ExtensionContext context) {
        return SpringExtension.getApplicationContext(context).getBean(FeatureToggleService.class);
    }
}
