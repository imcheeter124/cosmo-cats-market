package com.cosmocats.market.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.market.AbstractIT;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.support.TestTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

// Security itself is tested in SecurityIT; here every request comes from an authenticated admin
@WithMockUser(username = "admin-cat", roles = "ADMIN")
@DisplayName("Order API")
class OrderControllerIT extends AbstractIT {

    private static final String ORDERS_URL = "/api/v1/orders";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ProductEntity starMilk;
    private ProductEntity cometYarn;

    @BeforeEach
    void setUpProducts() {
        starMilk = saveProduct("Star Milk", "12.50", 1);
        cometYarn = saveProduct("Comet Yarn Ball", "7.00", 2);
    }

    @Test
    void shouldPlaceOrderWithCurrentProductPrices() throws Exception {
        placeOrder(7, starMilk, 2, cometYarn, 1)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.cartId").value(7))
                .andExpect(jsonPath("$.customerId").value("admin-cat"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].price").value(12.50))
                .andExpect(jsonPath("$.total").value(32.00));

        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldReturnSameOrderByIdAndByCartId() throws Exception {
        String created = placeOrder(7, starMilk, 2, cometYarn, 1).andReturn().getResponse().getContentAsString();
        Long id = orderRepository.findByNaturalId(7L).orElseThrow().getId();

        String byId = mockMvc.perform(get(ORDERS_URL + "/" + id))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String byCart = mockMvc.perform(get(ORDERS_URL + "/by-cart/7"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(byId).isEqualTo(created);
        assertThat(byCart).isEqualTo(created);
    }

    @Test
    void shouldKeepPurchasePriceWhenProductPriceChanges() throws Exception {
        placeOrder(7, starMilk, 2, cometYarn, 1).andExpect(status().isCreated());

        mockMvc.perform(put("/api/v1/products/" + starMilk.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Star Milk\", \"price\": 99.99, \"categoryId\": 1}"))
                .andExpect(status().isOk());

        mockMvc.perform(get(ORDERS_URL + "/by-cart/7"))
                .andExpect(jsonPath("$.items[0].price").value(12.50))
                .andExpect(jsonPath("$.total").value(32.00));
    }

    @Test
    void shouldRejectSecondOrderForSameCart() throws Exception {
        placeOrder(7, starMilk, 1, cometYarn, 1).andExpect(status().isCreated());

        expectProblem(placeOrder(7, starMilk, 5, cometYarn, 5), 409)
                .andExpect(jsonPath("$.detail").value("Order for cart 7 already exists"));
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldRollBackWholeOrderWhenOneProductDoesNotExist() throws Exception {
        String body = """
                {"cartId": 7, "items": [
                  {"productId": %d, "quantity": 1},
                  {"productId": 999999, "quantity": 1}
                ]}
                """.formatted(starMilk.getId());

        expectProblem(mockMvc.perform(post(ORDERS_URL).contentType(MediaType.APPLICATION_JSON).content(body)), 400)
                .andExpect(jsonPath("$.detail").value("Product with id 999999 does not exist"));
        assertThat(orderRepository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"cartId\": 7, \"items\": []}",
            "{\"cartId\": 7}",
            "{\"cartId\": 0, \"items\": [{\"productId\": 1, \"quantity\": 1}]}",
            "{\"items\": [{\"productId\": 1, \"quantity\": 1}]}",
            "{\"cartId\": 7, \"items\": [{\"productId\": 1, \"quantity\": 0}]}",
            "{\"cartId\": 7, \"items\": [{\"productId\": 1, \"quantity\": 1001}]}",
            "{\"cartId\": 7, \"items\": [{\"quantity\": 1}]}",
            "{\"cartId\": 7, \"items\": [null]}"
    })
    void shouldRejectInvalidOrder(String body) throws Exception {
        expectProblem(mockMvc.perform(post(ORDERS_URL).contentType(MediaType.APPLICATION_JSON).content(body)), 400);
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void shouldReturnNotFoundForUnknownOrder() throws Exception {
        expectProblem(mockMvc.perform(get(ORDERS_URL + "/999999")), 404)
                .andExpect(jsonPath("$.detail").value("Order with id 999999 not found"));
        expectProblem(mockMvc.perform(get(ORDERS_URL + "/by-cart/999999")), 404)
                .andExpect(jsonPath("$.detail").value("Order for cart 999999 not found"));
    }

    @Test
    void shouldNotDeleteProductThatIsPartOfOrder() throws Exception {
        placeOrder(7, starMilk, 1, cometYarn, 1).andExpect(status().isCreated());

        expectProblem(mockMvc.perform(delete("/api/v1/products/" + starMilk.getId())), 409);
        assertThat(productRepository.existsById(starMilk.getId())).isTrue();
    }

    @Test
    void shouldReportBestSellingProductsIgnoringCancelledOrders() throws Exception {
        placeOrder(7, starMilk, 2, cometYarn, 1).andExpect(status().isCreated());
        placeOrder(8, starMilk, 3, cometYarn, 10).andExpect(status().isCreated());
        cancelOrder(8L);

        mockMvc.perform(get("/api/v1/reports/best-selling-products").header("X-API-KEY", TestTokens.REPORTING_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].productName").value("Star Milk"))
                .andExpect(jsonPath("$[0].totalQuantity").value(2))
                .andExpect(jsonPath("$[1].productName").value("Comet Yarn Ball"))
                .andExpect(jsonPath("$[1].totalQuantity").value(1));
    }

    @Test
    void shouldLimitReportSize() throws Exception {
        placeOrder(7, starMilk, 2, cometYarn, 1).andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/reports/best-selling-products").param("limit", "1")
                        .header("X-API-KEY", TestTokens.REPORTING_API_KEY))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].productName").value("Star Milk"));
        expectProblem(mockMvc.perform(get("/api/v1/reports/best-selling-products").param("limit", "0")
                .header("X-API-KEY", TestTokens.REPORTING_API_KEY)), 400);
    }

    @Test
    void shouldReturnCategoriesFromReferenceData() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Cosmic dairy"));
    }

    private ResultActions placeOrder(long cartId, ProductEntity first, int firstQuantity,
                                     ProductEntity second, int secondQuantity) throws Exception {
        String body = """
                {"cartId": %d, "items": [
                  {"productId": %d, "quantity": %d},
                  {"productId": %d, "quantity": %d}
                ]}
                """.formatted(cartId, first.getId(), firstQuantity, second.getId(), secondQuantity);
        return mockMvc.perform(post(ORDERS_URL).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void cancelOrder(Long cartId) {
        // There is no cancel endpoint yet, so the status is changed directly in the database
        jdbcTemplate.update("update orders set status = 'CANCELLED' where cart_id = ?", cartId);
    }

    private static ResultActions expectProblem(ResultActions result, int status) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status));
    }
}
