package com.cosmocats.market.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.market.AbstractIT;
import com.cosmocats.market.repository.entity.ProductEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("no-auth")
@DisplayName("no-auth profile for local development")
class NoAuthProfileIT extends AbstractIT {

    @Test
    void shouldServeApiWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/products")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/best-selling-products")).andExpect(status().isOk());
    }

    @Test
    void shouldRunRequestsAsConfiguredAdmin() throws Exception {
        mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Galaxy Catnip\", \"price\": 3.99, \"categoryId\": 3}"))
                .andExpect(status().isCreated());

        ProductEntity product = saveProduct("Star Milk", "12.50", 1);
        String order = """
                {"cartId": 7, "items": [{"productId": %d, "quantity": 1}]}
                """.formatted(product.getId());
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(order))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value("local-cat"));
    }
}
