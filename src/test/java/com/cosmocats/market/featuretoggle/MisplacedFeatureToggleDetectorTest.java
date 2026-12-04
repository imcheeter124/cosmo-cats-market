package com.cosmocats.market.featuretoggle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.market.featuretoggle.annotation.FeatureToggle;
import com.cosmocats.market.service.CosmoCatService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Misplaced @FeatureToggle")
class MisplacedFeatureToggleDetectorTest {

    private final MisplacedFeatureToggleDetector detector = new MisplacedFeatureToggleDetector();

    @Test
    void shouldRejectToggleOnInterface() {
        assertThatThrownBy(() -> detector.postProcessBeforeInitialization(new ToggledInterfaceImpl(), "bean"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("@FeatureToggle on ToggledInterface is ignored, Spring AOP doesn't see it on interfaces. "
                        + "Put it on ToggledInterfaceImpl or its method instead");
    }

    @Test
    void shouldRejectToggleOnInterfaceMethod() {
        assertThatThrownBy(() -> detector.postProcessBeforeInitialization(new ToggledMethodImpl(), "bean"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("@FeatureToggle on ToggledMethod.call() is ignored");
    }

    @Test
    void shouldAcceptToggleOnClass() {
        CosmoCatService service = new CosmoCatService();

        assertThat(detector.postProcessBeforeInitialization(service, "cosmoCatService")).isSameAs(service);
    }

    @FeatureToggle(FeatureToggles.COSMO_CATS)
    interface ToggledInterface {
    }

    interface ToggledMethod {
        @FeatureToggle(FeatureToggles.COSMO_CATS)
        void call();
    }

    static class ToggledInterfaceImpl implements ToggledInterface {
    }

    static class ToggledMethodImpl implements ToggledMethod {
        @Override
        public void call() {
        }
    }
}
