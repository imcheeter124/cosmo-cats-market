package com.cosmocats.market.featuretoggle;

import com.cosmocats.market.featuretoggle.annotation.FeatureToggle;
import java.lang.reflect.Method;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

/**
 * Spring AOP finds {@link FeatureToggle} only on a class and its methods. On an interface the annotation is silently
 * ignored and the method runs even with the feature off, so the application refuses to start instead.
 */
@Component
public class MisplacedFeatureToggleDetector implements BeanPostProcessor {

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        for (Class<?> type : ClassUtils.getAllInterfacesForClassAsSet(bean.getClass())) {
            if (type.isAnnotationPresent(FeatureToggle.class)) {
                throw misplaced(type.getSimpleName(), bean);
            }
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(FeatureToggle.class)) {
                    throw misplaced(type.getSimpleName() + "." + method.getName() + "()", bean);
                }
            }
        }
        return bean;
    }

    private static IllegalStateException misplaced(String place, Object bean) {
        return new IllegalStateException("@FeatureToggle on " + place + " is ignored, Spring AOP doesn't see it on "
                + "interfaces. Put it on " + bean.getClass().getSimpleName() + " or its method instead");
    }
}
