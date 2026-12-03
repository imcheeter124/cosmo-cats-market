package com.cosmocats.market.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cosmocats.market.AbstractIT;
import com.cosmocats.market.domain.Product;
import com.cosmocats.market.repository.entity.ProductEntity;
import com.cosmocats.market.service.ProductService;
import com.cosmocats.market.support.TestTokens;
import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Real tokens, signed with the test key and validated against the JWKS served by WireMock.
 */
@DisplayName("Security")
class SecurityIT extends AbstractIT {

    private static final String PRODUCTS_URL = "/api/v1/products";
    private static final String ORDERS_URL = "/api/v1/orders";
    private static final String REPORT_URL = "/api/v1/reports/best-selling-products";

    private static final String NEW_PRODUCT = """
            {"name": "Galaxy Catnip", "price": 3.99, "categoryId": 3}
            """;

    @Autowired
    private ProductService productService;

    private ProductEntity starMilk;

    @BeforeEach
    void setUpProducts() {
        starMilk = saveProduct("Star Milk", "12.50", 1);
    }

    @Test
    void shouldRequireTokenForApi() throws Exception {
        expectProblem(mockMvc.perform(get(PRODUCTS_URL)), 401)
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/unauthorized"))
                .andExpect(jsonPath("$.detail").value("Missing or invalid credentials"));
    }

    @Test
    void shouldLetCustomerBrowseProductsWithValidToken() throws Exception {
        mockMvc.perform(withToken(get(PRODUCTS_URL), TestTokens.token("space-cat", "CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Star Milk"));
    }

    static Stream<Arguments> invalidTokens() {
        return Stream.of(
                Arguments.of("expired", TestTokens.expiredToken("space-cat", "ADMIN")),
                Arguments.of("signed with an unknown key", TestTokens.tokenSignedWithUnknownKey("space-cat", "ADMIN")),
                Arguments.of("issued by someone else", TestTokens.tokenFromOtherIssuer("space-cat", "ADMIN")),
                Arguments.of("not a JWT at all", "definitely.not.a-jwt"),
                Arguments.of("unsigned (alg none)", unsignedToken())
        );
    }

    @ParameterizedTest(name = "token {0}")
    @MethodSource("invalidTokens")
    void shouldRejectInvalidToken(String description, String token) throws Exception {
        expectProblem(mockMvc.perform(withToken(get(PRODUCTS_URL), token)), 401);
    }

    @Test
    void shouldIgnoreBasicAuthentication() throws Exception {
        expectProblem(mockMvc.perform(get(PRODUCTS_URL).header(HttpHeaders.AUTHORIZATION, "Basic YWRtaW46YWRtaW4=")), 401);
    }

    @Test
    void shouldForbidTokenWithoutRoles() throws Exception {
        expectProblem(mockMvc.perform(withToken(get(PRODUCTS_URL), TestTokens.token("space-cat"))), 403)
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/forbidden"));
    }

    @Test
    void shouldForbidCustomerToChangeCatalog() throws Exception {
        String customer = TestTokens.token("space-cat", "CUSTOMER");

        expectProblem(mockMvc.perform(withToken(post(PRODUCTS_URL), customer)
                .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT)), 403);
        expectProblem(mockMvc.perform(withToken(delete(PRODUCTS_URL + "/" + starMilk.getId()), customer)), 403);
        assertThat(productRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldLetAdminChangeCatalog() throws Exception {
        mockMvc.perform(withToken(post(PRODUCTS_URL), TestTokens.token("boss-cat", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldTakeOrderOwnerFromTokenAndHideOrderFromOtherCustomers() throws Exception {
        String owner = TestTokens.token("space-cat", "CUSTOMER");
        String body = """
                {"cartId": 7, "customerId": "someone-else", "items": [{"productId": %d, "quantity": 1}]}
                """.formatted(starMilk.getId());

        mockMvc.perform(withToken(post(ORDERS_URL), owner).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value("space-cat"));
        Long orderId = orderRepository.findByNaturalId(7L).orElseThrow().getId();

        mockMvc.perform(withToken(get(ORDERS_URL + "/" + orderId), owner)).andExpect(status().isOk());
        mockMvc.perform(withToken(get(ORDERS_URL + "/" + orderId), TestTokens.token("boss-cat", "ADMIN")))
                .andExpect(status().isOk());

        String stranger = TestTokens.token("other-cat", "CUSTOMER");
        expectProblem(mockMvc.perform(withToken(get(ORDERS_URL + "/" + orderId), stranger)), 403);
        expectProblem(mockMvc.perform(withToken(get(ORDERS_URL + "/by-cart/7"), stranger)), 403);
    }

    @Test
    void shouldRequireApiKeyForReports() throws Exception {
        expectProblem(mockMvc.perform(get(REPORT_URL)), 401)
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "ApiKey"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"wrong-key", " ", "x"})
    void shouldRejectInvalidApiKey(String apiKey) throws Exception {
        expectProblem(mockMvc.perform(get(REPORT_URL).header("X-API-KEY", apiKey)), 401);
    }

    @Test
    void shouldNotAcceptUserTokenInsteadOfApiKey() throws Exception {
        expectProblem(mockMvc.perform(withToken(get(REPORT_URL), TestTokens.token("boss-cat", "ADMIN"))), 401);
    }

    @Test
    void shouldServeReportForValidApiKey() throws Exception {
        mockMvc.perform(get(REPORT_URL).header("X-API-KEY", TestTokens.REPORTING_API_KEY))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldProtectServiceMethodsEvenWithoutHttpRules() {
        // Method security works independently of URL rules: calling the service directly is checked too
        Product product = Product.builder()
                .name("Galaxy Catnip")
                .price(new BigDecimal("3.99"))
                .categoryId(3L)
                .build();

        assertThatThrownBy(() -> productService.create(product)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> productService.delete(starMilk.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(productService.getById(starMilk.getId()).getName()).isEqualTo("Star Milk");
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private static String unsignedToken() {
        String header = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes());
        String payload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(("{\"sub\":\"hacker\",\"iss\":\"" + TestTokens.ISSUER + "\",\"roles\":[\"ADMIN\"]}").getBytes());
        return header + "." + payload + ".";
    }

    private static ResultActions expectProblem(ResultActions result, int status) throws Exception {
        return result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status));
    }
}
