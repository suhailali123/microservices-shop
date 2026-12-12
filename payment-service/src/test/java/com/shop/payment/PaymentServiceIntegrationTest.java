package com.shop.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shop.payment.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = {"payment.failure-threshold=100.00", "outbox.relay.enabled=false",
        "eureka.client.enabled=false"})
@AutoConfigureMockMvc
class PaymentServiceIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("payment_test").withUsername("test").withPassword("test");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired OutboxEventRepository outbox;

    @Test
    void completesPaymentAndReusesIdempotentResult() throws Exception {
        long outboxCount = outbox.count();
        String request = """
                {"orderNumber":42,"amount":25.00,"idempotencyKey":"order-42","email":"buyer@example.com"}
                """;
        mvc.perform(post("/api/payment").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_COMPLETED"));
        mvc.perform(post("/api/payment").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_COMPLETED"));
        org.assertj.core.api.Assertions.assertThat(outbox.count()).isEqualTo(outboxCount + 1);
    }

    @Test
    void returnsFailureForDeclinedPayment() throws Exception {
        long outboxCount = outbox.count();
        mvc.perform(post("/api/payment").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderNumber":43,"amount":150.00,"idempotencyKey":"order-43","email":"buyer@example.com"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_FAILED"));
        org.assertj.core.api.Assertions.assertThat(outbox.count()).isEqualTo(outboxCount + 1);
    }
}
