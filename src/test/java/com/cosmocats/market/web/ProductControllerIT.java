package com.cosmocats.market.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.ResultActions;

// Security itself is tested in SecurityIT; here every request comes from an authenticated admin
@WithMockUser(username = "admin-cat", roles = "ADMIN")
@DisplayName("Product API")
class ProductControllerIT extends AbstractIT {

    private static final String PRODUCTS_URL = "/api/v1/products";
    private static final String VALIDATION_TYPE = "https://cosmo-cats.market/errors/validation";
    private static final String NOT_FOUND_TYPE = "https://cosmo-cats.market/errors/not-found";
    private static final String CONFLICT_TYPE = "https://cosmo-cats.market/errors/conflict";

    private static final String VALID_PRODUCT = """
            {
              "name": "Galaxy Catnip",
              "description": "Premium catnip from Andromeda",
              "price": 3.99,
              "categoryId": 3
            }
            """;

    private ProductEntity starMilk;
    private ProductEntity cometYarn;

    @BeforeEach
    void setUpProducts() {
        starMilk = saveProduct("Star Milk", "12.50", 1);
        cometYarn = saveProduct("Comet Yarn Ball", "7.00", 2);
    }

    @Test
    void shouldReturnProductById() throws Exception {
        mockMvc.perform(get(PRODUCTS_URL + "/" + starMilk.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(starMilk.getId()))
                .andExpect(jsonPath("$.name").value("Star Milk"))
                .andExpect(jsonPath("$.price").value(12.50))
                .andExpect(jsonPath("$.categoryId").value(1));
    }

    @Test
    void shouldReturnNotFoundProblemForUnknownProduct() throws Exception {
        expectProblem(mockMvc.perform(get(PRODUCTS_URL + "/999999")), 404, NOT_FOUND_TYPE)
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Product with id 999999 not found"))
                .andExpect(jsonPath("$.instance").value(PRODUCTS_URL + "/999999"));
    }

    @Test
    void shouldReturnFirstPageWithDefaults() throws Exception {
        mockMvc.perform(get(PRODUCTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Star Milk"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void shouldReturnRequestedPage() throws Exception {
        mockMvc.perform(get(PRODUCTS_URL).param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Comet Yarn Ball"))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void shouldReturnEmptyPageWhenPageIsOutOfRange() throws Exception {
        mockMvc.perform(get(PRODUCTS_URL).param("page", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101"})
    void shouldRejectInvalidPagination(String query) throws Exception {
        expectProblem(mockMvc.perform(get(PRODUCTS_URL + "?" + query)), 400, VALIDATION_TYPE);
    }

    @Test
    void shouldCreateProductAndStoreItInDatabase() throws Exception {
        String location = mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_PRODUCT))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Galaxy Catnip"))
                .andReturn().getResponse().getHeader("Location");

        Long id = Long.valueOf(location.substring(location.lastIndexOf('/') + 1));
        ProductEntity stored = productRepository.findById(id).orElseThrow();
        assertThat(stored.getName()).isEqualTo("Galaxy Catnip");
        assertThat(stored.getPrice()).isEqualByComparingTo("3.99");
        assertThat(stored.getCategory().getId()).isEqualTo(3L);
    }

    @Test
    void shouldCreateProductWithoutOptionalDescription() throws Exception {
        String body = """
                {"name": "Galaxy Catnip", "price": 3.99, "categoryId": 3}
                """;

        mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").doesNotExist());
    }

    @Test
    void shouldAllowSameNameInAnotherCategory() throws Exception {
        String body = """
                {"name": "Star Milk", "price": 3.99, "categoryId": 3}
                """;

        mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Star Milk", "star milk"})
    void shouldRejectDuplicateNameInSameCategory(String name) throws Exception {
        String body = "{\"name\": \"" + name + "\", \"price\": 3.99, \"categoryId\": 1}";

        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)),
                409, CONFLICT_TYPE);
        assertThat(productRepository.count()).isEqualTo(2);
    }

    @Test
    void shouldReturnAllValidationErrors() throws Exception {
        String body = """
                {"name": "", "price": -5}
                """;

        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)),
                400, VALIDATION_TYPE)
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors", hasItem("Field 'price' must be greater than 0")))
                .andExpect(jsonPath("$.errors", hasItem("Field 'categoryId' must not be null")))
                .andExpect(jsonPath("$.errors", hasItem("Field 'name' must not be blank")));

        assertThat(productRepository.count()).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\": \"ab\", \"price\": 1.00, \"categoryId\": 1}",
            "{\"name\": \"   \", \"price\": 1.00, \"categoryId\": 1}",
            "{\"name\": \"Galaxy Catnip\", \"price\": 0, \"categoryId\": 1}",
            "{\"name\": \"Galaxy Catnip\", \"categoryId\": 1}"
    })
    void shouldRejectInvalidProduct(String body) throws Exception {
        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)),
                400, VALIDATION_TYPE);
    }

    @Test
    void shouldRejectUnknownCategory() throws Exception {
        String body = """
                {"name": "Ghost Milk", "price": 1.00, "categoryId": 999}
                """;

        expectProblem(mockMvc.perform(post(PRODUCTS_URL).contentType(MediaType.APPLICATION_JSON).content(body)),
                400, VALIDATION_TYPE)
                .andExpect(jsonPath("$.detail").value("Category with id 999 does not exist"));
    }

    @Test
    void shouldUpdateProductInDatabase() throws Exception {
        String body = """
                {"name": "Star Milk Deluxe", "description": "Even fresher", "price": 15.00, "categoryId": 2}
                """;

        mockMvc.perform(put(PRODUCTS_URL + "/" + starMilk.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(starMilk.getId()))
                .andExpect(jsonPath("$.name").value("Star Milk Deluxe"))
                .andExpect(jsonPath("$.categoryId").value(2));

        ProductEntity stored = productRepository.findById(starMilk.getId()).orElseThrow();
        assertThat(stored.getName()).isEqualTo("Star Milk Deluxe");
        assertThat(stored.getPrice()).isEqualByComparingTo("15.00");
    }

    @Test
    void shouldKeepOwnNameWhenUpdatingOtherFields() throws Exception {
        String body = """
                {"name": "Star Milk", "price": 13.00, "categoryId": 1}
                """;

        mockMvc.perform(put(PRODUCTS_URL + "/" + starMilk.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(13.00));
    }

    @Test
    void shouldRejectUpdateToNameTakenInCategory() throws Exception {
        String body = """
                {"name": "Comet Yarn Ball", "price": 13.00, "categoryId": 2}
                """;

        expectProblem(mockMvc.perform(put(PRODUCTS_URL + "/" + starMilk.getId())
                .contentType(MediaType.APPLICATION_JSON).content(body)), 409, CONFLICT_TYPE);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingUnknownProduct() throws Exception {
        expectProblem(mockMvc.perform(put(PRODUCTS_URL + "/999999").contentType(MediaType.APPLICATION_JSON)
                .content(VALID_PRODUCT)), 404, NOT_FOUND_TYPE);
    }

    @Test
    void shouldRejectInvalidUpdate() throws Exception {
        String body = """
                {"name": "", "price": 1.00, "categoryId": 1}
                """;

        expectProblem(mockMvc.perform(put(PRODUCTS_URL + "/" + starMilk.getId())
                .contentType(MediaType.APPLICATION_JSON).content(body)), 400, VALIDATION_TYPE);

        assertThat(productRepository.findById(starMilk.getId()).orElseThrow().getName()).isEqualTo("Star Milk");
    }

    @Test
    void shouldDeleteProductIdempotently() throws Exception {
        mockMvc.perform(delete(PRODUCTS_URL + "/" + cometYarn.getId())).andExpect(status().isNoContent());
        mockMvc.perform(delete(PRODUCTS_URL + "/" + cometYarn.getId())).andExpect(status().isNoContent());

        assertThat(productRepository.existsById(cometYarn.getId())).isFalse();
        mockMvc.perform(get(PRODUCTS_URL + "/" + cometYarn.getId())).andExpect(status().isNotFound());
    }

    private static ResultActions expectProblem(ResultActions result, int status, String type) throws Exception {
        return result
                .andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(type))
                .andExpect(jsonPath("$.status").value(status));
    }
}
