package com.cosmocats.market.featuretoggle.aspect;

import static com.cosmocats.market.featuretoggle.FeatureToggles.COSMO_CATS;
import static com.cosmocats.market.featuretoggle.FeatureToggles.KITTY_PRODUCTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cosmocats.market.domain.KittyProduct;
import com.cosmocats.market.featuretoggle.FeatureToggleProxy;
import com.cosmocats.market.featuretoggle.FeatureToggleService;
import com.cosmocats.market.featuretoggle.annotation.FeatureToggle;
import com.cosmocats.market.featuretoggle.exception.FeatureNotAvailableException;
import com.cosmocats.market.service.KittyProductService;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Feature toggle aspect")
class FeatureToggleAspectTest {

    private final FeatureToggleService featureToggleService = new FeatureToggleService(Map.of());

    @Test
    void shouldApplyClassToggleToItsMethods() {
        KittyProductService kittyProductService =
                FeatureToggleProxy.wrap(new KittyProductService(), featureToggleService);

        assertThatThrownBy(kittyProductService::getKittyProducts)
                .isInstanceOf(FeatureNotAvailableException.class)
                .hasMessage("Feature 'kittyProducts' is not available");

        featureToggleService.setEnabled(KITTY_PRODUCTS, true);
        assertThat(kittyProductService.getKittyProducts())
                .extracting(KittyProduct::getName)
                .containsExactly("Mini Star Milk", "Tiny Comet Yarn Ball");
    }

    @Test
    void shouldLetMethodToggleWinOverClassToggle() {
        featureToggleService.setEnabled(COSMO_CATS, true);
        featureToggleService.setEnabled(KITTY_PRODUCTS, false);
        MixedFeatureService service = FeatureToggleProxy.wrap(new MixedFeatureService(), featureToggleService);

        assertThat(service.cosmoCatsFeature()).isEqualTo("cosmo cats");
        assertThatThrownBy(service::kittyFeature).isInstanceOf(FeatureNotAvailableException.class);
    }

    @Test
    void shouldNotRunMethodWhileFeatureIsOff(CapturedOutput output) {
        MixedFeatureService target = new MixedFeatureService();
        MixedFeatureService service = FeatureToggleProxy.wrap(target, featureToggleService);

        assertThatThrownBy(service::cosmoCatsFeature).isInstanceOf(FeatureNotAvailableException.class);
        assertThat(target.calls).isZero();
        assertThat(output).contains("Call to MixedFeatureService.cosmoCatsFeature() blocked: "
                + "feature 'cosmoCats' is off");
    }

    @FeatureToggle(KITTY_PRODUCTS)
    public static class MixedFeatureService {

        int calls;

        public String kittyFeature() {
            calls++;
            return "kitty";
        }

        @FeatureToggle(COSMO_CATS)
        public String cosmoCatsFeature() {
            calls++;
            return "cosmo cats";
        }
    }
}
