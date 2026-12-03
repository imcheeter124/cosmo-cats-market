package com.cosmocats.market.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.market.AbstractIT;
import com.cosmocats.market.repository.entity.ProductEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Requests a careless or malicious client could send. Every error must still be
 * answered in RFC 9457 format and must never leave broken data behind.
 */
// Security itself is tested in SecurityIT; here every request comes from an authenticated admin
@WithMockUser(username = "admin-cat", roles = "ADMIN")
@DisplayName("Product API chaos scenarios")
class ProductApiChaosIT extends AbstractIT {

    private static final String PRODUCTS_URL = "/api/v1/products";

    private ProductEntity starMilk;

    @BeforeEach
    void setUpProducts() {
        starMilk = saveProduct("Star Milk", "12.50", 1);
        saveProduct("Comet Yarn Ball", "7.00", 2);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": \"Galaxy Catnip\", \"price\": 3.99, ",
            "not a json at all",
            "{\"name\": \"Galaxy Catnip\", \"price\": \"cheap\", \"categoryId\": 1}",
            "{\"name\": \"Galaxy Catnip\", \"price\": 3.99, \"categoryId\": \"one\"}",
            "null"
    })
    void shouldAnswerBrokenJsonWithProblemDetail(String body) throws Exception {
        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)), 400);
        expectNoProductsCreated();
    }

    @Test
    void shouldAnswerMissingBodyWithProblemDetail() throws Exception {
        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON)), 400);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1.5", "99999999999999999999"})
    void shouldAnswerInvalidIdWithProblemDetail(String id) throws Exception {
        expectProblem(mockMvc.perform(get(PRODUCTS_URL + "/" + id)), 400);
    }

    @Test
    void shouldAnswerNonNumericPaginationWithProblemDetail() throws Exception {
        expectProblem(mockMvc.perform(get(PRODUCTS_URL).param("page", "first")), 400);
    }

    @Test
    void shouldAnswerUnsupportedMediaTypeWithProblemDetail() throws Exception {
        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.TEXT_PLAIN).content("Star Milk")), 415);
    }

    @Test
    void shouldAnswerUnsupportedMethodWithProblemDetail() throws Exception {
        expectProblem(mockMvc.perform(patch(PRODUCTS_URL + "/1").contentType(MediaType.APPLICATION_JSON).content("{}")),
                405);
    }

    @Test
    void shouldAnswerUnknownEndpointWithProblemDetail() throws Exception {
        // Every path without an explicit security rule is denied, even for an admin
        expectProblem(mockMvc.perform(get("/api/v1/unicorns")), 403);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.001", "12.999", "100000000000.00"})
    void shouldRejectPriceThatIsNotAValidAmountOfMoney(String price) throws Exception {
        String body = "{\"name\": \"Galaxy Catnip\", \"price\": " + price + ", \"categoryId\": 1}";

        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)), 400);
        expectNoProductsCreated();
    }

    @Test
    void shouldRejectHugeName() throws Exception {
        String body = "{\"name\": \"" + "a".repeat(10_000) + "\", \"price\": 1.00, \"categoryId\": 1}";

        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)), 400);
    }

    @Test
    void shouldIgnoreIdSentByClient() throws Exception {
        String body = """
                {"id": 1, "name": "Galaxy Catnip", "price": 3.99, "categoryId": 1}
                """;

        mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("\"id\": 1", "\"id\": " + starMilk.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(not(starMilk.getId().intValue())));

        mockMvc.perform(get(PRODUCTS_URL + "/" + starMilk.getId())).andExpect(jsonPath("$.name").value("Star Milk"));
    }

    @Test
    void shouldAcceptValuesExactlyAtDatabaseColumnLimits() throws Exception {
        String body = "{\"name\": \"" + "n".repeat(100) + "\", \"description\": \"" + "d".repeat(1000)
                + "\", \"price\": 9999999999.99, \"categoryId\": 1}";

        mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldRejectDescriptionLongerThanDatabaseColumn() throws Exception {
        String body = "{\"name\": \"Galaxy Catnip\", \"description\": \"" + "d".repeat(1001)
                + "\", \"price\": 1.00, \"categoryId\": 1}";

        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)), 400);
        expectNoProductsCreated();
    }

    private void expectNoProductsCreated() {
        assertThat(productRepository.count()).isEqualTo(2);
    }

    private static void expectProblem(ResultActions result, int status) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.title").exists())
                .andExpect(jsonPath("$.instance").exists());
    }
}
