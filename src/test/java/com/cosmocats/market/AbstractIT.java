package com.cosmocats.market;

import com.cosmocats.market.repository.CategoryRepository;
import com.cosmocats.market.repository.OrderRepository;
import com.cosmocats.market.repository.ProductRepository;
import com.cosmocats.market.repository.entity.ProductEntity;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class for integration tests: the whole application against a real PostgreSQL in Docker.
 * The container is started once and shared by all test classes; data is cleaned before every test.
 */
@SpringBootTest(properties = "spring.liquibase.contexts=test")
@AutoConfigureMockMvc
public abstract class AbstractIT {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));

    static {
        POSTGRES.start();
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ProductRepository productRepository;

    @Autowired
    protected OrderRepository orderRepository;

    @Autowired
    protected CategoryRepository categoryRepository;

    @BeforeEach
    void cleanDatabase() {
        // Order items are removed by ON DELETE CASCADE, categories are reference data from Liquibase
        orderRepository.deleteAllInBatch();
        productRepository.deleteAllInBatch();
    }

    protected ProductEntity saveProduct(String name, String price, long categoryId) {
        ProductEntity product = new ProductEntity();
        product.setName(name);
        product.setDescription("Description of " + name);
        product.setPrice(new BigDecimal(price));
        product.setCategory(categoryRepository.getReferenceById(categoryId));
        return productRepository.save(product);
    }
}
