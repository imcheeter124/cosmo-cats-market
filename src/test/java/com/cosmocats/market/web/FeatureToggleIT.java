package com.cosmocats.market.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.market.AbstractIT;
import com.cosmocats.market.featuretoggle.DisabledFeatureToggle;
import com.cosmocats.market.featuretoggle.EnabledFeatureToggle;
import com.cosmocats.market.featuretoggle.FeatureToggleService;
import com.cosmocats.market.featuretoggle.FeatureToggles;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;

@WithMockUser(username = "space-cat", roles = "CUSTOMER")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Feature toggles over HTTP")
class FeatureToggleIT extends AbstractIT {

    @Autowired
    private FeatureToggleService featureToggleService;

    @Test
    void shouldListCosmoCatsWhileFeatureIsOn() throws Exception {
        // feature.cosmoCats.enabled=true in application.properties
        mockMvc.perform(get("/api/v1/cosmo-cats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("Luna"))
                .andExpect(jsonPath("$[0].homePlanet").value("Moon"));
    }

    @Test
    @Order(1)
    @DisabledFeatureToggle(FeatureToggles.COSMO_CATS)
    void shouldAnswerNotFoundWhileFeatureIsOff() throws Exception {
        mockMvc.perform(get("/api/v1/cosmo-cats"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/feature-disabled"))
                .andExpect(jsonPath("$.title").value("Feature not available"))
                .andExpect(jsonPath("$.detail").value("Feature 'cosmoCats' is not available"))
                .andExpect(jsonPath("$.instance").value("/api/v1/cosmo-cats"));
    }

    @Test
    @Order(2)
    void shouldRestoreFlagAfterTest() {
        assertThat(featureToggleService.isEnabled(FeatureToggles.COSMO_CATS)).isTrue();
    }

    @Test
    void shouldHideKittyProductsByDefault() throws Exception {
        // feature.kittyProducts.enabled=false in application.properties
        mockMvc.perform(get("/api/v1/kitty-products"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Feature 'kittyProducts' is not available"));
    }

    @Test
    @EnabledFeatureToggle(FeatureToggles.KITTY_PRODUCTS)
    void shouldListKittyProductsWhenFeatureIsSwitchedOn() throws Exception {
        mockMvc.perform(get("/api/v1/kitty-products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Mini Star Milk"))
                .andExpect(jsonPath("$[0].price").value(4.99));
    }

    @Test
    @WithAnonymousUser
    void shouldCheckAuthenticationBeforeFeatureToggle() throws Exception {
        mockMvc.perform(get("/api/v1/cosmo-cats")).andExpect(status().isUnauthorized());
    }
}
