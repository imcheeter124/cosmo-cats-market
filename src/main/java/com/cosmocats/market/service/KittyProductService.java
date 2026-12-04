package com.cosmocats.market.service;

import com.cosmocats.market.domain.KittyProduct;
import com.cosmocats.market.featuretoggle.FeatureToggles;
import com.cosmocats.market.featuretoggle.annotation.FeatureToggle;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * The whole service is one feature, so the toggle is put on the class and covers every method.
 */
@Service
@FeatureToggle(FeatureToggles.KITTY_PRODUCTS)
public class KittyProductService {

    private static final List<KittyProduct> KITTY_PRODUCTS = List.of(
            KittyProduct.builder().name("Mini Star Milk").price(new BigDecimal("4.99")).build(),
            KittyProduct.builder().name("Tiny Comet Yarn Ball").price(new BigDecimal("2.49")).build());

    public List<KittyProduct> getKittyProducts() {
        return KITTY_PRODUCTS;
    }
}
